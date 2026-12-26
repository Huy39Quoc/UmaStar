import type {
  ApprovalStatus,
  CustomerType,
  DocType,
  OrderStatus,
  Role,
  TransportType,
  TripStatus,
} from "@/types/domain";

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
}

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
  deliveredTrips: number;
  onTimeTrips: number;
  lateTrips: number;
  onTimeRatePercent: number | null;
  averageDelayMinutes: number | null;
  byTransportType: {
    transportType: TransportType;
    scheduledTrips: number;
    onTimeTrips: number;
    lateTrips: number;
    onTimeRatePercent: number | null;
  }[];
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
      approvalStatus: ApprovalStatus;
      docNumber: string | null;
      fileUrl: string | null;
      issueDate: string | null;
      expiryDate: string | null;
      rejectReason: string | null;
      agency: "MINISTRY_OF_AGRICULTURE" | "CUSTOMS" | "QUARANTINE_UNIT" | null;
      agencyRefNo: string | null;
      uploadedByName: string | null;
      verifiedByName: string | null;
    }[];
  }[];
}

export interface TripTracking {
  tripId: string;
  sequenceNo: number;
  status: TripStatus;
  vehicleCodeOrPlate: string;
  currentLat: number | null;
  currentLng: number | null;
  lastLocationAt: string | null;
  stops: {
    id: string;
    sequenceNo: number;
    locationName: string;
    latitude: number | null;
    longitude: number | null;
    plannedArrival: string | null;
    actualArrival: string | null;
  }[];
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
  rating: number | null;
  feedback: string | null;
}
