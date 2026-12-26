export interface TimelineProps {
  items: { title: string; time: string; by?: string | null; note?: string | null }[];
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
