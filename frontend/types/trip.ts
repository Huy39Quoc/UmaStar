import type { TripStatus, VehicleStatus, VehicleType } from "@/types/domain";

export type StopType = "ORIGIN" | "REST" | "QUARANTINE" | "FUEL" | "CUSTOMS" | "TRANSIT" | "DESTINATION" | "OTHER";
export type AssignmentRole = "DRIVER" | "ESCORT";

export type StopStatus = "PENDING" | "ARRIVED" | "CLEARED" | "SKIPPED";

export interface TripStop {
  id: string;
  sequenceNo: number;
  stopType: StopType;
  customTypeName: string | null;
  locationName: string;
  cityId: string | null;
  latitude: number | null;
  longitude: number | null;
  plannedArrival: string;
  plannedDeparture: string | null;
  actualArrival: string | null;
  status: StopStatus;
}

export interface TripAssignment {
  id: string;
  userId: string;
  fullName: string;
  phone: string | null;
  assignmentRole: AssignmentRole;
}

/** Chuyến kèm điểm dừng và phân công. Máy chủ chưa có API đọc dạng này, xem BACKEND_GAPS.md. */
export interface Trip {
  id: string;
  orderId: string;
  orderCode: string;
  sequenceNo: number;
  vehicle: { id: string; vehicleType: VehicleType; codeOrPlate: string; capacityHorses: number; carrierName: string | null };
  flightNumber: string | null;
  plannedStart: string;
  plannedEnd: string;
  status: TripStatus;
  confirmed: boolean;
  cancelReason: string | null;
  stops: TripStop[];
  assignments: TripAssignment[];
}

export interface TripInput {
  vehicleId: string;
  flightNumber: string | null;
  plannedStart: string;
  plannedEnd: string;
}

export type StopInput = Omit<TripStop, "id" | "sequenceNo" | "actualArrival" | "status">;

/** Phần thực tế của chuyến, lấy từ `/trips/{id}/tracking`. */
export interface LiveTrip {
  actualStart: string | null;
  currentLat: number | null;
  currentLng: number | null;
  lastLocationAt: string | null;
  stops: TripStop[];
}

export interface StatusLogInput {
  stopId: string;
  status: "ARRIVED_STOP" | "CUSTOMS_CLEARED";
  reportedAt: string;
  note: string;
  photoUrl: string | null;
}

export interface HorseConditionLog {
  id: string;
  horseId: string;
  horseName: string;
  stage: "PRE_DEPARTURE" | "IN_TRANSIT" | "ON_ARRIVAL";
  condition: "STABLE" | "NOT_EATING" | "STRESSED" | "CLIMATE_CHANGE";
  note: string | null;
  photoUrls: string[];
  recordedByName: string;
  recordedAt: string;
}

export interface VehicleInput {
  vehicleType: VehicleType;
  codeOrPlate: string;
  capacityHorses: number;
  carrierName: string | null;
  status: VehicleStatus;
}
