import type { ReactNode } from "react";
import type { CustomerTask, Journey } from "@/lib/customer-rules";
import type { CustomerHandover, CustomerTrip, OrderDossier, OrderHorseInput } from "@/types/customer";
import type { Country, OrderDetail } from "@/types/domain";
import type { DocumentChecklist, Horse, LegalDocument } from "@/types/manager";
import type { HorseConditionLog } from "@/types/trip";

export interface JourneyLineProps {
  journey: Journey;
  /** Hiện tên mọi mốc (dùng khi có ít mốc, tên ngắn). */
  labelled?: boolean;
}

export interface FactListProps {
  items: { label: string; value: ReactNode }[];
}

export interface FolioProps {
  id?: string;
  title: string;
  aside?: ReactNode;
  children: ReactNode;
}

export interface WorkHeaderProps {
  title: string;
  children?: ReactNode;
}

export interface TaskListProps {
  tasks: CustomerTask[];
}

export interface OrderRowProps {
  order: OrderDetail;
  documents?: DocumentChecklist;
}

export interface HorsePortraitProps {
  name: string;
  photo?: string;
  className?: string;
}

export interface OrderHeroProps {
  dossier: OrderDossier;
}

export interface TripStopsProps {
  trips: CustomerTrip[];
}

export interface JourneyMapProps extends TripStopsProps {
  domestic: boolean;
}

export interface HealthNotesProps {
  logs: HorseConditionLog[];
}

export interface HandoverNoteProps {
  handover: CustomerHandover;
  onConfirm: () => void;
}

export interface ConfirmHandoverDialogProps {
  handover: CustomerHandover;
  onClose: () => void;
  onDone: () => void;
}

export interface DocumentLineProps {
  doc: LegalDocument;
  uploadable: boolean;
  onUpload: () => void;
}

export interface UploadDocumentDialogProps {
  doc: LegalDocument;
  horseName: string;
  /** Giấy phải còn hạn ít nhất tới ngày này (yyyy-MM-dd). */
  validUntil: string;
  onClose: () => void;
  onDone: () => void;
}

export interface PlaceFieldsProps {
  title: string;
  countries: Country[];
  countryId: string;
  cityId: string;
  address: string;
  error?: string;
  onChange: (value: { countryId?: string; cityId?: string; address?: string }) => void;
}

export interface HorseChoiceProps {
  horse: Horse;
  value: OrderHorseInput | undefined;
  /** Đơn khác đang giữ con ngựa trong cùng thời gian. */
  conflict?: OrderDetail;
  onChange: (value: OrderHorseInput | undefined) => void;
}

export interface OrderFormProps {
  /** Có thì là sửa đơn, không thì đặt mới. */
  order?: OrderDetail;
}

export interface HorseDialogProps {
  horse: Horse | null;
  onClose: () => void;
  onDone: () => void;
}
