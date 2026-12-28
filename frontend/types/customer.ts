import type { Country, CustomerType, OrderDetail } from "@/types/domain";
import type { DocumentChecklist, Handover, Horse, HorseSex, Notification, TripTracking } from "@/types/manager";
import type { HorseConditionLog, StopType } from "@/types/trip";

/** Một chặng như khách hàng thấy trong `/orders/{id}/tracking`. */
export type CustomerTrip = Omit<TripTracking, "stops"> & {
  plannedStart: string;
  plannedEnd: string;
  actualStart: string | null;
  actualEnd: string | null;
  stops: (TripTracking["stops"][number] & {
    stopType: StopType;
    /** Tên loại khi `stopType` là OTHER. */
    customTypeName: string | null;
    plannedDeparture: string | null;
    actualDeparture: string | null;
  })[];
};

export interface CustomerHandover extends Handover {
  id: string;
  tripId: string;
  tripSequenceNo: number;
  confirmedAt: string | null;
}

export interface CustomerNotification extends Notification {
  type: "DOC_REQUIRED" | "STATUS_UPDATE" | "INCIDENT_ALERT" | "CLEARANCE_DONE" | "DELIVERED" | "ROUTE_CHANGE" | "ORDER_UPDATE";
}

export interface CustomerProfile {
  id: string;
  organizationName: string;
  customerType: CustomerType;
  taxCode: string | null;
  address: string | null;
  country: Country | null;
}

export interface CustomerProfileInput {
  organizationName: string;
  taxCode: string | null;
  address: string | null;
  countryId: string | null;
}

export interface HorseInput {
  name: string;
  microchipNo: string;
  passportNo: string | null;
  breed: string | null;
  sex: HorseSex | null;
  birthDate: string | null;
  color: string | null;
  weightKg: number | null;
  healthNotes: string | null;
}

export interface OrderHorseInput {
  horseId: string;
  preTransportNote: string | null;
  specialNote: string | null;
  preTransportPhotoUrls: string[];
}

export interface OrderInput {
  originCountryId: string;
  originCityId: string;
  originAddress: string | null;
  destCountryId: string;
  destCityId: string;
  destAddress: string | null;
  requestedDeparture: string;
  requestedArrival: string | null;
  specialRequirements: string | null;
  horses: OrderHorseInput[];
}

/** Mọi thứ của một đơn mà khách hàng xem được. */
export interface OrderDossier {
  order: OrderDetail;
  documents: DocumentChecklist;
  trips: CustomerTrip[];
  handovers: CustomerHandover[];
  health: HorseConditionLog[];
}

export interface CustomerOverview {
  orders: OrderDetail[];
  horses: Horse[];
  /** Giấy tờ của các đơn chưa kết thúc, theo mã đơn. */
  documents: Record<string, DocumentChecklist>;
}
