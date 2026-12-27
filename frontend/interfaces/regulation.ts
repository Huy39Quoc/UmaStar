import type { Regulation } from "@/types/domain";

export interface RegulationDialogProps {
  /** null là thêm mới. */
  regulation: Regulation | null;
  /** Mọi quy định hiện có, để cảnh báo trùng. */
  existing: Regulation[];
  onClose: () => void;
  onSaved: () => void;
}
