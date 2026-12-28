import type { Place } from "@/lib/geoapify";
import type { OrderDetail, UserProfile, Vehicle } from "@/types/domain";
import type { DocumentChecklist, Horse } from "@/types/manager";
import type { AssignmentRole, StatusLogInput, StopInput, StopType, Trip, TripAssignment, TripStop, VehicleInput } from "@/types/trip";

export interface StopDialogProps {
  /** Không có là thêm mới. */
  stop?: TripStop;
  /** Điền sẵn khi thêm từ bản đồ hoặc ô tìm kiếm. */
  initial?: Partial<StopInput>;
  /** Loại đã có trong chặng; điểm xuất phát và điểm đến chỉ được có một. */
  used: StopType[];
  busy?: boolean;
  onClose: () => void;
  onSave: (input: StopInput) => void;
}

export interface StatusLogDialogProps {
  stops: TripStop[];
  actualStart: string | null;
  busy?: boolean;
  onClose: () => void;
  onSave: (input: StatusLogInput) => void;
}

export interface VehicleDialogProps {
  /** Không có là thêm mới. */
  vehicle?: Vehicle;
  busy?: boolean;
  onClose: () => void;
  onSave: (input: VehicleInput) => void;
  onDelete: () => void;
}

export interface PlannerMapProps {
  legs: {
    id: string;
    byRoad: boolean;
    stops: { id: string; at: readonly [number, number]; mark: string; label: string }[];
  }[];
  activeId: string;
  /** Không sửa được thì không kéo ghim, bấm bản đồ không làm gì. */
  editable: boolean;
  onPick: (latitude: number, longitude: number) => void;
  onMove: (stopId: string, latitude: number, longitude: number) => void;
  onSelectLeg: (id: string) => void;
}

export interface PlaceSearchProps {
  label: string;
  onPick: (place: Place) => void;
}

export interface OrderPanelProps {
  order: OrderDetail;
  /** Null khi máy chủ chưa cho đọc. */
  documents: DocumentChecklist | null;
  horses: Horse[];
}

export interface LegPanelProps {
  trip: Trip;
  /** Các chuyến khác còn giữ phương tiện, nhân sự trùng giờ với chặng này. */
  clashes: Trip[];
  order: OrderDetail;
  vehicles: Vehicle[];
  staff: Record<AssignmentRole, UserProfile[]>;
  busy: boolean;
  run: (action: () => Promise<unknown>, message: string) => Promise<void>;
  /** Chèn điểm mới vào vị trí `index` trong danh sách. */
  onInsertStop: (index: number) => void;
  onEditStop: (stop: TripStop) => void;
  onDeleteStop: (stop: TripStop) => void;
  onRemove: (assignment: TripAssignment) => void;
  onCancel: () => void;
}
