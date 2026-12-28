import type { ReactNode } from "react";
import type { Customer, Horse } from "@/types/manager";
import type { HorseConditionLog } from "@/types/trip";

export interface StaffHeaderProps {
  title: string;
  description: ReactNode;
  children?: ReactNode;
}

export interface PillTabsProps<T extends string> {
  value: T;
  options: { value: T; label: string; count?: number }[];
  onChange: (value: T) => void;
}

export interface SwitchRowProps {
  label: string;
  hint?: string;
  checked: boolean;
  onChange: (checked: boolean) => void;
}

export interface CustomerDrawerProps {
  customer: Customer;
  horses: Horse[];
  onClose: () => void;
}

export interface HorseHealthLogProps {
  logs: HorseConditionLog[];
}

export interface BarChartProps {
  title: string;
  bars: { label: string; value: number; text: string }[];
}

export interface RouteMapProps {
  /** Toạ độ [kinh độ, vĩ độ]. */
  points: { at: readonly [number, number]; label: string; mark: string; highlight?: boolean; detail?: string }[];
  /** Lộ trình gốc (nét mảnh). */
  original?: readonly (readonly [number, number])[];
  /** Chuyến đi xe tải: đường bám theo đường bộ. */
  byRoad?: boolean;
  /** Nhiều chuyến nối tiếp; có thì vẽ theo từng chuyến thay cho đường nối `points`. */
  legs?: { stops: (readonly [number, number])[]; byRoad: boolean }[];
  /** Đường thực tế đã đi theo GPS, mỗi chuyến một đoạn. */
  travelled?: (readonly [number, number])[][];
  /** Điểm đánh dấu nằm ngoài lộ trình (không nối đường). */
  markers?: { at: readonly [number, number]; label: string; mark: string }[];
  className?: string;
}
