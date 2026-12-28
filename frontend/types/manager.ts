import type { Regulation } from "@/types/domain";
import type {
  ApprovalStatus,
  CustomerType,
  DocType,
  OrderStatus,
  Role,
  TransportType,
  TripStatus,
} from "@/types/domain";
import type { StopStatus, StopType } from "@/types/trip";

export type Severity = "LOW" | "MEDIUM" | "HIGH" | "CRITICAL";
export type IncidentStatus = "OPEN" | "HANDLING" | "RESOLVED";
export type IncidentType =
  | "VEHICLE_BREAKDOWN"
  | "TRAFFIC_JAM"
  | "HORSE_MEDICAL"
  | "BAD_WEATHER"
  | "BORDER_CONGESTION"
  | "ROUTE_DEVIATION"
  | "UNEXPECTED_STOP";
export type ChangeStatus = "PENDING" | "APPROVED" | "REJECTED";
export type HorseSex = "STALLION" | "MARE" | "GELDING" | "COLT" | "FILLY";

export interface Notification {
  id: string;
  title: string;
  message: string;
  orderId: string | null;
  read: boolean;
  createdAt: string;
}

export interface Incident {
  id: string;
  orderId: string;
  orderCode: string;
  tripSequenceNo: number;
  horseName: string | null;
  incidentType: IncidentType;
  severity: Severity;
  status: IncidentStatus;
  description: string;
  photoUrl: string | null;
  reportedByName: string;
  reportedAt: string;
  resolutionNote: string | null;
  resolvedByName: string | null;
  resolvedAt: string | null;
  latitude: number | null;
  longitude: number | null;
}

export interface RouteChange {
  id: string;
  orderId: string;
  orderCode: string;
  incidentId: string | null;
  reason: string;
  oldRouteSummary: string | null;
  newRouteSummary: string;
  extraCost: number | null;
  newEta: string | null;
  requestedByName: string;
  requestedAt: string;
  status: ChangeStatus;
  decisionNote: string | null;
  approvedByName: string | null;
  decidedAt: string | null;
}

export interface Customer {
  id: string;
  fullName: string;
  email: string;
  phone: string | null;
  organizationName: string;
  customerType: CustomerType;
  address: string | null;
  taxCode?: string | null;
  country?: { name: string; isoCode: string } | null;
}

export interface Horse {
  id: string;
  ownerName: string;
  name: string;
  microchipNo: string;
  breed: string | null;
  sex: HorseSex | null;
  weightKg: number | null;
  passportNo?: string | null;
  birthDate?: string | null;
  color?: string | null;
  healthNotes?: string | null;
}

export type TrackingIncident = Pick<Incident, "id" | "incidentType" | "severity" | "status" | "description" | "horseName" | "reportedAt">;

export interface StaffUserInput {
  fullName: string;
  email: string;
  password: string;
  phone?: string;
  role: Role;
}

export interface CountryRecord {
  id: string;
  isoCode: string;
  name: string;
  nameVi: string | null;
  homeCountry: boolean;
  partner: boolean;
  active: boolean;
}

export interface CityRecord {
  id: string;
  countryId: string;
  countryName: string;
  name: string;
  nameVi: string | null;
  region: string | null;
  timezone: string;
  hasAirport: boolean;
  active: boolean;
}

export type CountryInput = Omit<CountryRecord, "id">;
export type CityInput = Omit<CityRecord, "id" | "countryName">;

export interface RevenueReport {
  groups: { key: string; label: string; currency: string; orderCount: number; totalRevenue: number }[];
  totals: { currency: string; orderCount: number; totalRevenue: number }[];
}

export interface CostReport {
  summaries: {
    currency: string;
    orderCount: number;
    ordersWithActualCost: number;
    totalQuotedPrice: number;
    totalActualCost: number;
    variance: number;
    totalApprovedExtraCost: number;
  }[];
  topOverruns: {
    orderId: string;
    orderCode: string;
    currency: string;
    quotedPrice: number;
    actualCost: number;
    variance: number;
    approvedExtraCost: number;
  }[];
}

export interface OnTimeReport {
  toleranceMinutes: number;
  deliveredTrips: number;
  scheduledTrips: number;
  onTimeTrips: number;
  lateTrips: number;
  onTimeRatePercent: number | null;
  averageDelayMinutes: number | null;
  maxDelayMinutes: number | null;
  byTransportType: {
    transportType: TransportType;
    scheduledTrips: number;
    onTimeTrips: number;
    lateTrips: number;
    onTimeRatePercent: number | null;
  }[];
}

export type DocumentAgency = "MINISTRY_OF_AGRICULTURE" | "CUSTOMS" | "QUARANTINE_UNIT";

export type RegulationInput = Pick<
  Regulation,
  "countryId" | "cityId" | "checkpointName" | "requirementType" | "description" | "requiredDocTypes" | "quarantineDays" | "effectiveDate" | "active"
>;

/** Quốc gia / thành phố để chọn, lấy từ API công khai (mọi vai trò gọi được). */
export interface PlaceOption {
  id: string;
  /** Chỉ quốc gia mới có. */
  isoCode?: string;
  name: string;
  nameVi?: string | null;
}

export interface DocumentUploadInput {
  file: File;
  docNumber: string;
  issueDate?: string;
  expiryDate?: string;
  docTypeOther?: string;
}

export interface DocumentChecklist {
  orderId: string;
  orderCode: string;
  orderStatus: OrderStatus;
  totalCount: number;
  approvedCount: number;
  missingCount: number;
  rejectedCount: number;
  horses: {
    horseId: string;
    horseName: string;
    documents: {
      id: string;
      docType: DocType;
      /** Giấy tờ khác là giấy gì. */
      docTypeOther?: string | null;
      approvalStatus: ApprovalStatus;
      docNumber: string | null;
      fileUrl: string | null;
      issueDate: string | null;
      expiryDate: string | null;
      rejectReason: string | null;
      agency: DocumentAgency | null;
      agencyRefNo: string | null;
      uploadedByName: string | null;
      verifiedByName: string | null;
      submittedAt?: string | null;
      approvedAt?: string | null;
    }[];
  }[];
}

export interface TripStatusLog {
  id: string;
  stopId: string | null;
  /** Điều phối viên nhập thay tổ hiện trường. */
  manual?: boolean;
  /** Ảnh biên bản tại mốc này. */
  photoUrl: string | null;
  stopLocationName: string | null;
  status: "DEPARTED" | "ARRIVED_STOP" | "CUSTOMS_CLEARED" | "DELIVERED" | "STOP_SKIPPED" | "STOP_REVERTED";
  reportedByName: string | null;
  reportedAt: string;
  note: string | null;
}

export type RevenueGroupBy = "MONTH" | "CUSTOMER" | "TRANSPORT_TYPE";

export interface TripTracking {
  tripId: string;
  sequenceNo: number;
  status: TripStatus;
  vehicleCodeOrPlate: string;
  plannedStart?: string | null;
  actualStart?: string | null;
  plannedEnd?: string | null;
  actualEnd?: string | null;
  currentLat: number | null;
  currentLng: number | null;
  lastLocationAt: string | null;
  stops: {
    id: string;
    sequenceNo: number;
    stopType?: StopType;
    /** Tên loại điểm dừng khi `stopType` là OTHER. */
    customTypeName?: string | null;
    locationName: string;
    latitude: number | null;
    longitude: number | null;
    plannedArrival: string | null;
    plannedDeparture?: string | null;
    actualArrival: string | null;
    actualDeparture?: string | null;
    status: StopStatus;
  }[];
  statusLogs: TripStatusLog[];
  /** Các điểm GPS đã đi qua, theo thứ tự thời gian. */
  path: { latitude: number; longitude: number }[];
  openIncidents?: TrackingIncident[];
}

export interface Handover {
  receiverName: string;
  receiverPhone: string | null;
  handoverLocation: string;
  horseConditionOnArrival: string | null;
  photoUrl: string | null;
  signatureUrl: string | null;
  handedOverByName: string;
  handedOverAt: string;
  confirmedByCustomer: boolean;
  confirmedAt: string | null;
  rating: number | null;
  feedback: string | null;
}

export type LegalDocument = DocumentChecklist["horses"][number]["documents"][number];

export interface IncidentInput {
  incidentType: IncidentType;
  severity: Severity;
  description: string;
  horseId: string | null;
  latitude: number | null;
  longitude: number | null;
  photoUrl: string | null;
}

export interface RouteChangeInput {
  reason: string;
  newRouteSummary: string;
  extraCost: number;
  newEta: string;
}
