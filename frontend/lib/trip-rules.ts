import type { StatusDisplay } from "@/lib/format";
import type { OrderStatus, TransportType, TripStatus, VehicleStatus, VehicleType } from "@/types/domain";
import type { StopStatus, StopType, Trip, TripInput, TripStop } from "@/types/trip";

export const STOP_TYPE_LABELS: Record<StopType, string> = {
  ORIGIN: "Xuất phát",
  REST: "Nghỉ",
  QUARANTINE: "Kiểm dịch",
  FUEL: "Tiếp nhiên liệu",
  CUSTOMS: "Hải quan",
  TRANSIT: "Quá cảnh",
  DESTINATION: "Điểm đến",
  OTHER: "Khác",
};

/** Backend coi mọi phương tiện không phải khoang máy bay là đi đường bộ. */
export const isRoad = (type: VehicleType) => type !== "AIR_STALL";

/** Backend chỉ cho lập, sửa lịch và xác nhận chuyến khi đơn ở các trạng thái này. */
export const canPlan = (status: OrderStatus) => ["APPROVED", "DOC_PROCESSING", "READY"].includes(status);

/** Lý do chưa xác nhận được kế hoạch, cùng quy tắc với backend (`TripServiceImpl.confirmTrip`). */
export function confirmProblems(
  trip: Trip,
  order: { status: OrderStatus; transportType: TransportType; horseCount: number },
  vehicleStatus: VehicleStatus | undefined,
  now = Date.now(),
): string[] {
  const has = (type: StopType) => trip.stops.some((stop) => stop.stopType === type);
  const assigned = (role: string) => trip.assignments.some((item) => item.assignmentRole === role);
  return [
    !canPlan(order.status) && "Đơn đã qua giai đoạn lập chuyến",
    Date.parse(trip.plannedStart) < now && "Giờ xuất phát đã qua",
    vehicleStatus !== "AVAILABLE" && "Phương tiện không sẵn sàng",
    trip.vehicle.capacityHorses < order.horseCount && "Phương tiện không đủ chỗ",
    !has("ORIGIN") && "Thiếu điểm xuất phát",
    !has("DESTINATION") && "Thiếu điểm đến",
    order.transportType === "INTERNATIONAL" && !has("CUSTOMS") && "Thiếu điểm hải quan",
    !assigned("ESCORT") && "Chưa có nhân viên đi kèm",
    isRoad(trip.vehicle.vehicleType) && !assigned("DRIVER") && "Chưa có tài xế",
  ].filter((item): item is string => Boolean(item));
}

/** Các mốc điều phối viên ghi thay được lúc này, cùng quy tắc với backend. */
export function loggableStops(stops: TripStop[]) {
  return {
    ARRIVED_STOP: stops.filter((stop) => stop.status === "PENDING").slice(0, 1),
    CUSTOMS_CLEARED: stops.filter((stop) => stop.stopType === "CUSTOMS" && stop.status === "ARRIVED"),
  };
}

/** Điểm dừng điều phối viên chỉnh tay được sang trạng thái nào, cùng quy tắc với `TripStopStatusServiceImpl`. */
export function stopAdjustment(stops: TripStop[], index: number): StopStatus | null {
  const { stopType, status } = stops[index];
  if (stopType === "ORIGIN") return null;
  if (status === "PENDING") return stopType === "DESTINATION" ? null : "SKIPPED";
  if (status === "CLEARED") return "ARRIVED";
  return stops.slice(index + 1).every((stop) => stop.status === "PENDING") ? "PENDING" : null;
}

/** Dời giờ các điểm dừng theo lịch mới của chặng, giữ nguyên tỉ lệ để hai đầu luôn khớp giờ đi và giờ đến. */
export function rescaleStops(trip: Pick<Trip, "plannedStart" | "plannedEnd" | "stops">, input: Pick<TripInput, "plannedStart" | "plannedEnd">): TripStop[] {
  const from = Date.parse(trip.plannedStart);
  const start = Date.parse(input.plannedStart);
  const ratio = (Date.parse(input.plannedEnd) - start) / (Date.parse(trip.plannedEnd) - from);
  const shift = (iso: string) => new Date(start + (Date.parse(iso) - from) * ratio).toISOString();
  return trip.stops.map((stop) => ({
    ...stop,
    plannedArrival: shift(stop.plannedArrival),
    plannedDeparture: stop.plannedDeparture && shift(stop.plannedDeparture),
  }));
}

/** Hai lịch có chạm nhau không. */
export const overlaps = (a: Pick<TripInput, "plannedStart" | "plannedEnd">, b: Pick<TripInput, "plannedStart" | "plannedEnd">) =>
  Date.parse(a.plannedStart) <= Date.parse(b.plannedEnd) && Date.parse(b.plannedStart) <= Date.parse(a.plannedEnd);

/** Chuyến còn giữ phương tiện và nhân sự. */
export const holdsResources = (status: TripStatus) => status !== "CANCELLED" && status !== "DELIVERED";

/**
 * Vị trí chen một điểm mới vào giữa lộ trình sao cho đi vòng ít nhất (khoảng cách xấp xỉ trên mặt phẳng,
 * đủ để chọn đoạn). Trả về chỉ số của điểm đứng sau; cần ít nhất hai điểm.
 */
export function insertionIndex(path: (readonly [number, number])[], point: readonly [number, number]) {
  const gap = (a: readonly [number, number], b: readonly [number, number]) => Math.hypot(a[0] - b[0], a[1] - b[1]);
  const detour = path.slice(1).map((to, i) => gap(path[i], point) + gap(point, to) - gap(path[i], to));
  return detour.indexOf(Math.min(...detour)) + 1;
}

/** Điểm xuất phát và điểm đến đứng yên; các điểm ở giữa mới đổi chỗ được cho nhau. */
export function canSwap(stops: TripStop[], index: number, step: -1 | 1) {
  const movable = (stop: TripStop | undefined) => !!stop && stop.stopType !== "ORIGIN" && stop.stopType !== "DESTINATION";
  return movable(stops[index]) && movable(stops[index + step]);
}

export const isStarted = (status: TripStatus) => status !== "PLANNED" && status !== "CANCELLED";

/** Chặng đã khởi hành mở màn theo dõi, còn lại mở bản đồ kế hoạch của đơn. */
export const tripHref = (trip: Pick<Trip, "id" | "orderId" | "status">) =>
  isStarted(trip.status) ? `/trips/${trip.id}/tracking` : `/planning/${trip.orderId}?leg=${trip.id}`;

export const STOP_STATUS_META = {
  PENDING: { label: "Chưa đến", tone: "neutral" },
  ARRIVED: { label: "Đã đến", tone: "success" },
  CLEARED: { label: "Đã thông quan", tone: "success" },
  SKIPPED: { label: "Bỏ qua", tone: "warning" },
} as const;

export function tripBadge(trip: Trip, hasIncident: boolean): Pick<StatusDisplay, "label" | "tone"> {
  if (trip.status === "CANCELLED") return { label: "Đã hủy", tone: "neutral" };
  if (trip.status === "PLANNED") return trip.confirmed ? { label: "Đã xác nhận", tone: "success" } : { label: "Chờ xác nhận", tone: "warning" };
  if (hasIncident) return { label: "Sự cố", tone: "danger" };
  if (trip.status === "DELIVERED") return { label: "Đã tới đích", tone: "success" };
  return { label: "Đang chạy", tone: "info" };
}

/** `datetime-local` cần giờ địa phương không kèm múi giờ. */
export function toLocalInput(iso: string | null | undefined) {
  if (!iso) return "";
  const date = new Date(iso);
  return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
}
