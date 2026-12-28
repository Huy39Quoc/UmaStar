import type {
  ApprovalStatus,
  DocType,
  OrderStatus,
  RequirementType,
  Role,
  TripStatus,
  UserStatus,
  VehicleStatus,
  VehicleType,
} from "@/types/domain";

export type StatusTone =
  | "success"
  | "info"
  | "warning"
  | "danger"
  | "inspection"
  | "neutral";

export interface StatusDisplay {
  label: string;
  code: string;
  tone: StatusTone;
}

export const ROLE_LABELS: Record<Role, string> = {
  LOGISTICS_MANAGER: "Quản lý Điều hành Logistics",
  TRANSPORT_SPECIALIST: "Chuyên viên Thủ tục & Kiểm dịch",
  FLEET_COORDINATOR: "Điều phối viên Đội xe & Lộ trình",
  DRIVER: "Tài xế vận chuyển",
  ESCORT: "Nhân viên đi kèm chăm sóc ngựa",
  CUSTOMER: "Khách hàng (CLB / Chủ ngựa)",
};

export const USER_STATUS_META: Record<UserStatus, StatusDisplay> = {
  ACTIVE: { label: "Hoạt động", code: "ACTIVE", tone: "success" },
  INACTIVE: { label: "Vô hiệu hóa", code: "INACTIVE", tone: "neutral" },
  LOCKED: { label: "Đã khóa", code: "LOCKED", tone: "danger" },
};

export const ORDER_STATUS_META: Record<OrderStatus, StatusDisplay> = {
  PENDING: { label: "Chờ duyệt", code: "PENDING", tone: "warning" },
  APPROVED: { label: "Đã duyệt", code: "APPROVED", tone: "info" },
  REJECTED: { label: "Từ chối", code: "REJECTED", tone: "danger" },
  DOC_PROCESSING: {
    label: "Xử lý hồ sơ",
    code: "DOC_PROCESSING",
    tone: "inspection",
  },
  READY: { label: "Sẵn sàng", code: "READY", tone: "success" },
  IN_TRANSIT: { label: "Đang vận chuyển", code: "IN_TRANSIT", tone: "info" },
  DELIVERED: { label: "Đã giao", code: "DELIVERED", tone: "success" },
  COMPLETED: { label: "Hoàn tất", code: "COMPLETED", tone: "success" },
  CANCELLED: { label: "Đã hủy", code: "CANCELLED", tone: "neutral" },
};

export const TRIP_STATUS_META: Record<TripStatus, StatusDisplay> = {
  PLANNED: { label: "Đã lập kế hoạch", code: "PLANNED", tone: "neutral" },
  DEPARTED: { label: "Đã khởi hành", code: "DEPARTED", tone: "info" },
  IN_TRANSIT: { label: "Đang chạy", code: "IN_TRANSIT", tone: "info" },
  DELIVERED: { label: "Đã tới đích", code: "DELIVERED", tone: "success" },
  CANCELLED: { label: "Đã hủy", code: "CANCELLED", tone: "danger" },
};

export const APPROVAL_STATUS_META: Record<ApprovalStatus, StatusDisplay> = {
  MISSING: { label: "Thiếu hồ sơ", code: "MISSING", tone: "danger" },
  SUBMITTED: { label: "Đã nộp", code: "SUBMITTED", tone: "info" },
  UNDER_REVIEW: {
    label: "Đang thẩm định",
    code: "UNDER_REVIEW",
    tone: "inspection",
  },
  APPROVED: { label: "Đã duyệt", code: "APPROVED", tone: "success" },
  REJECTED: { label: "Cần bổ sung", code: "REJECTED", tone: "warning" },
};

export const VEHICLE_STATUS_META: Record<VehicleStatus, StatusDisplay> = {
  AVAILABLE: { label: "Sẵn sàng", code: "AVAILABLE", tone: "success" },
  IN_USE: { label: "Đang vận hành", code: "IN_USE", tone: "info" },
  MAINTENANCE: { label: "Bảo trì", code: "MAINTENANCE", tone: "warning" },
};

export const VEHICLE_TYPE_LABELS: Record<VehicleType, string> = {
  HORSE_TRUCK: "Xe tải chuyên dụng",
  AIR_STALL: "Khoang hàng không",
  CRATE: "Thùng vận chuyển",
};

export const DOC_TYPE_LABELS: Record<DocType, string> = {
  VACCINATION_CERT: "Chứng nhận tiêm phòng",
  HORSE_PASSPORT: "Hộ chiếu ngựa",
  EXPORT_PERMIT: "Giấy phép xuất cảnh",
  IMPORT_PERMIT: "Giấy phép nhập cảnh",
  HEALTH_CERT: "Chứng nhận kiểm dịch y tế",
  OTHER: "Giấy tờ khác",
};

/** Tên giấy tờ, kèm mô tả nếu là loại khác. */
export const documentName = (doc: { docType: DocType; docTypeOther?: string | null }) =>
  doc.docType === "OTHER" && doc.docTypeOther ? doc.docTypeOther : DOC_TYPE_LABELS[doc.docType];

export const REQUIREMENT_TYPE_LABELS: Record<RequirementType, string> = {
  HEALTH: "Y tế",
  QUARANTINE: "Kiểm dịch",
  CUSTOMS: "Hải quan",
};

/** Format currency per v3 convention: $19,600.00 */
export function formatCurrency(
  amount: number | string | null | undefined,
  currency = "USD",
): string {
  if (amount === null || amount === undefined || amount === "") return "—";
  const numeric = typeof amount === "string" ? Number(amount) : amount;
  if (Number.isNaN(numeric)) return "—";

  return new Intl.NumberFormat("en-US", {
    style: "currency",
    currency,
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(numeric);
}

/** Format ISO/LocalDate to dd/MM/yyyy per v3 convention: 01/12/2026 */
export function formatDate(value: string | Date | null | undefined): string {
  if (!value) return "—";
  const date = typeof value === "string" ? new Date(value) : value;
  if (Number.isNaN(date.getTime())) return "—";

  return new Intl.DateTimeFormat("vi-VN", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
  }).format(date);
}

/** Ngày theo giờ của người dùng, dạng yyyy-MM-dd để gửi lên máy chủ. */
export function toIsoDay(date: Date): string {
  return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 10);
}

/** Format ISO timestamp to dd/MM/yyyy HH:mm */
export function formatDateTime(
  value: string | Date | null | undefined,
): string {
  if (!value) return "—";
  const date = typeof value === "string" ? new Date(value) : value;
  if (Number.isNaN(date.getTime())) return "—";

  const time = new Intl.DateTimeFormat("vi-VN", {
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  }).format(date);
  return `${formatDate(date)} ${time}`;
}

export const SEVERITY_META = {
  LOW: { label: "Thấp", tone: "neutral" },
  MEDIUM: { label: "Trung bình", tone: "info" },
  HIGH: { label: "Cao", tone: "warning" },
  CRITICAL: { label: "Khẩn cấp", tone: "danger" },
} as const;

export const INCIDENT_STATUS_META = {
  OPEN: { label: "Mới báo cáo", tone: "warning" },
  HANDLING: { label: "Đang xử lý", tone: "info" },
  RESOLVED: { label: "Đã giải quyết", tone: "success" },
} as const;

export const INCIDENT_TYPE_LABELS = {
  VEHICLE_BREAKDOWN: "Hỏng xe",
  TRAFFIC_JAM: "Kẹt xe",
  HORSE_MEDICAL: "Y tế ngựa",
  BAD_WEATHER: "Thời tiết xấu",
  BORDER_CONGESTION: "Tắc cửa khẩu",
  ROUTE_DEVIATION: "Lệch tuyến",
  UNEXPECTED_STOP: "Dừng bất thường",
} as const;

export const CHANGE_STATUS_META = {
  PENDING: { label: "Chờ duyệt", tone: "warning" },
  APPROVED: { label: "Đã duyệt", tone: "success" },
  REJECTED: { label: "Từ chối", tone: "danger" },
} as const;

export const ROLE_SHORT: Record<Role, string> = {
  LOGISTICS_MANAGER: "Logistics Manager",
  TRANSPORT_SPECIALIST: "Chuyên viên Kiểm dịch",
  FLEET_COORDINATOR: "Điều phối viên Đội xe",
  DRIVER: "Tài xế",
  ESCORT: "Nhân viên đi kèm",
  CUSTOMER: "Khách hàng",
};

export const ROLE_TAGLINES: Record<Role, string> = {
  LOGISTICS_MANAGER: "Điều hành logistics",
  TRANSPORT_SPECIALIST: "Thủ tục & Kiểm dịch",
  FLEET_COORDINATOR: "Điều hành đội xe",
  DRIVER: "Vận chuyển",
  ESCORT: "Chăm sóc ngựa",
  CUSTOMER: "Cổng chủ ngựa",
};

export const AGENCY_LABELS = {
  MINISTRY_OF_AGRICULTURE: "Bộ Nông nghiệp (MOA)",
  CUSTOMS: "Hải quan",
  QUARANTINE_UNIT: "Đơn vị kiểm dịch",
} as const;

export const HORSE_CONDITION_META = {
  STABLE: { label: "Ổn định", tone: "success" },
  NOT_EATING: { label: "Bỏ ăn", tone: "warning" },
  STRESSED: { label: "Căng thẳng", tone: "warning" },
  CLIMATE_CHANGE: { label: "Phản ứng khí hậu", tone: "warning" },
} as const;

export const CONDITION_STAGE_LABELS = { PRE_DEPARTURE: "Trước khi đi", IN_TRANSIT: "Trên đường", ON_ARRIVAL: "Khi đến" } as const;

export const TRIP_LOG_LABELS = {
  DEPARTED: "Khởi hành",
  ARRIVED_STOP: "Đã đến",
  CUSTOMS_CLEARED: "Đã thông quan",
  DELIVERED: "Đã bàn giao",
  STOP_SKIPPED: "Bỏ qua điểm dừng",
  STOP_REVERTED: "Hoàn tác mốc",
} as const;

export const HORSE_SEX_LABELS = {
  STALLION: "Đực",
  MARE: "Cái",
  GELDING: "Thiến",
  COLT: "Đực non",
  FILLY: "Cái non",
} as const;

/** Backend ghi giờ dạng ISO vào chuỗi mô tả lộ trình cũ; đổi sang giờ hiển thị. */
export function formatRouteSummary(value: string | null): string {
  return value ? value.replace(/\d{4}-\d{2}-\d{2}T[\d:.]+Z/g, (iso) => formatDateTime(iso)) : "—";
}
