import type { RouteMapProps } from "@/interfaces/staff";
import type { OrderDetail } from "@/types/domain";
import type { Horse, TrackingIncident, TripTracking } from "@/types/manager";
import type { HorseConditionLog } from "@/types/trip";

export interface SpecialistOrderProps {
  order: OrderDetail;
}

export interface SpecialistJourneyProps {
  order: OrderDetail;
  trips: TripTracking[];
  trip: TripTracking | undefined;
  incidents: TrackingIncident[];
  logs: HorseConditionLog[];
  leg: string;
  onLegChange: (leg: string) => void;
  shown: TripTracking[];
  map: RouteMapProps;
}

export interface HorsePanelProps {
  horse: Horse;
  orders: OrderDetail[];
}
