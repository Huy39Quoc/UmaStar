import type { LegalDocument } from "@/types/manager";

export interface DocumentDialogProps {
  doc: LegalDocument;
  horseName: string;
  onClose: () => void;
}

export interface DocumentActionDialogProps extends DocumentDialogProps {
  busy: boolean;
  /** Chạy thao tác; đóng hộp thoại khi thành công, giữ nguyên nội dung khi lỗi. */
  onSubmit: (action: () => Promise<void>, message: string) => void;
}

export interface DocumentUploadDialogProps extends DocumentActionDialogProps {
  /** Giấy phải còn hạn ít nhất tới ngày này (yyyy-MM-dd). */
  minExpiry: string;
}

export interface SpecialistOverviewProps {
  userId: string;
}
