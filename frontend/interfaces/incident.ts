import type { IncidentInput, RouteChangeInput } from "@/types/manager";
import type { Trip } from "@/types/trip";
export interface TimelineProps {
  items: { title: string; time: string; by?: string | null; note?: string | null; photoUrl?: string | null }[];
}

export interface ReasonDialogProps {
  title: string;
  label: string;
  confirmLabel: string;
  destructive?: boolean;
  busy: boolean;
  maxLength?: number;
  onClose: () => void;
  onConfirm: (text: string) => void;
}

export interface IncidentReportDialogProps {
  /** Các chuyến đang chạy; một chuyến thì chọn sẵn. */
  trips: Trip[];
  busy?: boolean;
  onClose: () => void;
  onSave: (trip: Trip, input: IncidentInput, horseName: string | null) => void;
}

export interface RouteChangeDialogProps {
  currency: string;
  busy?: boolean;
  onClose: () => void;
  onSave: (input: RouteChangeInput) => void;
}
