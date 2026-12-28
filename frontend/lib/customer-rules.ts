import { DOC_TYPE_LABELS, documentName, formatDate, formatDateTime, formatRouteSummary, INCIDENT_STATUS_META, INCIDENT_TYPE_LABELS } from "@/lib/format";
import type { CustomerTrip, OrderInput } from "@/types/customer";
import type { ApprovalStatus, OrderDetail, OrderStatus } from "@/types/domain";
import type { DocumentChecklist } from "@/types/manager";

const HOUR = 3_600_000;
/** Sự kiện trên `window` khi có thông báo vừa được đánh dấu đã đọc. */
export const READ_EVENT = "umastar:notifications-read";
/** Mặc định của máy chủ (`ORDER_MIN_ADVANCE_DAYS`). */
export const MIN_ADVANCE_DAYS = 3;
/** Mặc định của máy chủ (`JOBS_AUTO_CONFIRM_DAYS`): quá hạn thì biên bản bàn giao tự được xác nhận. */
const AUTO_CONFIRM_DAYS = 7;
export const autoConfirmAt = (handedOverAt: string) => new Date(Date.parse(handedOverAt) + AUTO_CONFIRM_DAYS * 24 * HOUR);

const CODE_LABELS: Record<string, string> = {
  ...DOC_TYPE_LABELS,
  ...INCIDENT_TYPE_LABELS,
  ...Object.fromEntries(Object.entries(INCIDENT_STATUS_META).map(([code, meta]) => [code, meta.label])),
};

/** Máy chủ ghi mã và giờ ISO vào nội dung thông báo; đổi sang chữ người dùng đọc được. */
export const readableNotice = (text: string) =>
  formatRouteSummary(text).replace(/\b[A-Z]+(?:_[A-Z]+)*\b/g, (code) => (Object.hasOwn(CODE_LABELS, code) ? CODE_LABELS[code].toLowerCase() : code));

export const isActive = (status: OrderStatus) => !["REJECTED", "COMPLETED", "CANCELLED"].includes(status);
export const canEdit = (status: OrderStatus) => status === "PENDING";
export const canCancel = (status: OrderStatus) => ["PENDING", "APPROVED", "DOC_PROCESSING"].includes(status);
export const canUpload = (status: ApprovalStatus) => status === "MISSING" || status === "REJECTED";

/** Đơn chưa kết thúc khác đang giữ con ngựa trong khoảng thời gian này. */
export function horseConflict(horseId: string, departure: string, arrival: string | null, orders: OrderDetail[], exceptId: string | null) {
  const [from, to] = [Date.parse(departure), Date.parse(arrival ?? departure)];
  if (Number.isNaN(from)) return undefined;
  return orders.find(
    (order) =>
      order.id !== exceptId &&
      isActive(order.status) &&
      order.horses.some((horse) => horse.horseId === horseId) &&
      Date.parse(order.requestedDeparture) <= to &&
      Date.parse(order.requestedArrival ?? order.requestedDeparture) >= from,
  );
}

export type OrderProblems = Partial<Record<"origin" | "destination" | "departure" | "arrival" | "horses", string>>;

/** Các lỗi khách tự sửa được, cùng quy tắc với máy chủ. */
export function orderProblems(input: OrderInput, now = Date.now()): OrderProblems {
  const problems: OrderProblems = {};
  if (!input.originCityId) problems.origin = "Chọn thành phố đón ngựa.";
  if (!input.destCityId) problems.destination = "Chọn thành phố giao ngựa.";
  else if (input.destCityId === input.originCityId) problems.destination = "Nơi giao phải khác nơi đón.";
  if (!input.requestedDeparture) problems.departure = "Chọn ngày giờ khởi hành.";
  else if (Date.parse(input.requestedDeparture) < now + MIN_ADVANCE_DAYS * 24 * HOUR) problems.departure = `Đặt trước ít nhất ${MIN_ADVANCE_DAYS} ngày.`;
  if (input.requestedArrival && input.requestedArrival <= input.requestedDeparture) problems.arrival = "Giờ đến phải sau giờ khởi hành.";
  if (!input.horses.length) problems.horses = "Chọn ít nhất một con ngựa.";
  else if (input.horses.some((horse) => !horse.preTransportPhotoUrls.length)) problems.horses = "Mỗi con ngựa cần ít nhất một ảnh hiện trạng.";
  return problems;
}

/** Tên trạng thái giấy tờ theo cách khách hàng hiểu. */
export const DOCUMENT_STATE = {
  MISSING: { label: "Cần nộp", tone: "warning" },
  REJECTED: { label: "Cần nộp lại", tone: "danger" },
  SUBMITTED: { label: "UmaStar đã nhận", tone: "info" },
  UNDER_REVIEW: { label: "Cơ quan đang duyệt", tone: "inspection" },
  APPROVED: { label: "Đạt", tone: "success" },
} as const;

export interface CustomerTask {
  key: string;
  title: string;
  detail: string;
  action: string;
  href: string;
}

/** Giấy tờ khách còn phải nộp; chỉ nộp được khi đơn đang xử lý hồ sơ. */
export const dueDocuments = (list: DocumentChecklist | undefined) =>
  list?.orderStatus === "DOC_PROCESSING"
    ? list.horses.flatMap((horse) => horse.documents.filter((doc) => canUpload(doc.approvalStatus)).map((doc) => ({ doc, horse })))
    : [];

/** Những việc đang chờ khách, việc nào cũng dẫn tới đúng chỗ làm. */
export function customerTasks(orders: OrderDetail[], documents: Record<string, DocumentChecklist>): CustomerTask[] {
  return [...orders]
    .sort((a, b) => a.requestedDeparture.localeCompare(b.requestedDeparture))
    .flatMap((order) => {
      if (order.status === "DELIVERED") {
        return [{
          key: order.id,
          title: `Xác nhận đã nhận ngựa ở ${order.destination.cityName}`,
          detail: order.horses.map((horse) => horse.horseName).join(", "),
          action: "Xem biên bản",
          href: `/my/orders/${order.id}#ban-giao`,
        }];
      }
      return dueDocuments(documents[order.id]).map(({ doc, horse }) => ({
        key: doc.id,
        title: `${doc.approvalStatus === "REJECTED" ? "Nộp lại" : "Nộp"} ${documentName(doc).toLowerCase()} của ${horse.horseName}`,
        detail: doc.rejectReason ?? `Cho chuyến tới ${order.destination.cityName}, đi ngày ${formatDate(order.requestedDeparture)}.`,
        action: "Nộp giấy tờ",
        href: `/my/documents#${doc.id}`,
      }));
    });
}

/** Một câu cho biết đơn đang ở đâu. */
export function orderNews(order: OrderDetail, documents?: DocumentChecklist): string {
  const due = dueDocuments(documents).length;
  switch (order.status) {
    case "PENDING":
      return "UmaStar đang xem yêu cầu và sẽ gửi báo giá.";
    case "APPROVED":
      return "Đã duyệt, đang chuẩn bị hồ sơ.";
    case "DOC_PROCESSING":
      return due ? `Còn ${due} giấy tờ cần bạn nộp.` : "Giấy tờ của bạn đã đủ, đang chờ cơ quan duyệt.";
    case "READY":
      return "Đã sẵn sàng, chờ ngày khởi hành.";
    case "IN_TRANSIT":
      return "Ngựa đang trên đường.";
    case "DELIVERED":
      return "Ngựa đã tới nơi, chờ bạn xác nhận.";
    case "COMPLETED":
      return "Đã giao và xác nhận xong.";
    case "REJECTED":
      return order.rejectReason ? `Không nhận được đơn: ${order.rejectReason}` : "UmaStar không nhận được đơn này.";
    case "CANCELLED":
      return order.cancelReason ? `Đã hủy: ${order.cancelReason}` : "Đơn đã hủy.";
  }
}

export interface JourneyNode {
  label: string;
  detail: string | null;
  done: boolean;
}

export interface Journey {
  nodes: JourneyNode[];
  /** Vị trí trên đường, tính theo số thứ tự mốc; ở giữa hai mốc là đang di chuyển. */
  position: number;
}

const STAGES = ["Gửi yêu cầu", "Duyệt và báo giá", "Hoàn tất giấy tờ", "Khởi hành", "Nhận ngựa"];
const STAGES_DONE: Record<OrderStatus, number> = {
  PENDING: 1, REJECTED: 1, CANCELLED: 1, APPROVED: 2, DOC_PROCESSING: 2, READY: 3, IN_TRANSIT: 4, DELIVERED: 4, COMPLETED: 5,
};

export function stageJourney(status: OrderStatus): Journey {
  const done = STAGES_DONE[status];
  return { nodes: STAGES.map((label, index) => ({ label, detail: null, done: index < done })), position: done - 1 };
}

/** Nối các chặng thành một đường. Cuối chặng này là đầu chặng sau nên chỉ tính một lần. */
export function routeJourney(trips: CustomerTrip[]): Journey {
  const nodes: (JourneyNode & { at: string | null })[] = [];
  for (const trip of trips) {
    for (const stop of trip.stops) {
      if (stop.status === "SKIPPED") continue;
      const done = stop.status !== "PENDING" || Boolean(stop.actualArrival) || (stop.stopType === "ORIGIN" && Boolean(trip.actualStart));
      const at = stop.actualArrival ?? stop.plannedArrival;
      const previous = nodes[nodes.length - 1];
      if (previous?.label === stop.locationName) previous.done ||= done;
      else nodes.push({ label: stop.locationName, detail: at, at, done });
    }
  }
  const last = nodes.findLastIndex((node) => node.done);
  const moving = trips.some((trip) => trip.status === "DEPARTED" || trip.status === "IN_TRANSIT");
  return { nodes, position: Math.max(last, 0) + (moving && last < nodes.length - 1 ? 0.5 : 0) };
}

/** Khách không xem được loại phương tiện, nên chặng ngắn coi là đi đường bộ. */
export function isRoadLeg(points: readonly (readonly [number, number])[], domestic: boolean): boolean {
  if (domestic) return true;
  const [first, last] = [points[0], points[points.length - 1]];
  // shortcut: 4 độ (khoảng 400 km), cần loại phương tiện từ máy chủ nếu có chặng xe đường dài qua biên giới.
  return Boolean(first && last) && Math.hypot(first[0] - last[0], first[1] - last[1]) < 4;
}

const COUNT_WORDS = ["", "Một", "Hai", "Ba", "Bốn", "Năm", "Sáu", "Bảy", "Tám", "Chín"];
export const horseCountText = (count: number) => `${COUNT_WORDS[count] ?? count} chú ngựa`;

/** Số ngày còn lại, làm tròn lên. */
export const daysUntil = (iso: string) => Math.ceil((Date.parse(iso) - Date.now()) / (24 * HOUR));

/** "13:20, 28/12" */
export function shortTime(iso: string | null | undefined): string {
  if (!iso) return "—";
  const [day, time] = formatDateTime(iso).split(" ");
  return `${time}, ${day.slice(0, 5)}`;
}

/** Giá trị cho ô `datetime-local`, theo giờ trên máy người dùng. */
export function toLocalInput(value: string | number): string {
  const date = new Date(value);
  return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
}
