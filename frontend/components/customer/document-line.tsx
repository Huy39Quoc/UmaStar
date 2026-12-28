import { FileLink } from "@/components/ui/file-link";
import { StatusBadge } from "@/components/ui/status-badge";
import type { DocumentLineProps } from "@/interfaces/customer";
import { BUTTON_PRIMARY, LINK } from "@/lib/customer-classes";
import { DOCUMENT_STATE } from "@/lib/customer-rules";
import { AGENCY_LABELS, documentName, formatDate } from "@/lib/format";

export function DocumentLine({ doc, uploadable, onUpload }: DocumentLineProps) {
  const state = DOCUMENT_STATE[doc.approvalStatus];
  const facts = [doc.docNumber && `Số ${doc.docNumber}`, doc.issueDate && `cấp ${formatDate(doc.issueDate)}`, doc.expiryDate && `hạn ${formatDate(doc.expiryDate)}`].filter(Boolean).join(", ");
  const agency = doc.agency && [AGENCY_LABELS[doc.agency], doc.agencyRefNo && `mã ${doc.agencyRefNo}`].filter(Boolean).join(", ");
  const history = [
    doc.submittedAt && `Nộp ${formatDate(doc.submittedAt)}${doc.uploadedByName ? ` bởi ${doc.uploadedByName}` : ""}`,
    doc.approvedAt && `đạt ${formatDate(doc.approvedAt)}${doc.verifiedByName ? `, ${doc.verifiedByName} xác minh` : ""}`,
  ]
    .filter(Boolean)
    .join(", ");

  return (
    <li id={doc.id} className="grid scroll-mt-28 grid-cols-[minmax(0,1fr)_auto] items-center gap-x-5 gap-y-1 py-4 target:bg-accent/20">
      <div className="min-w-0">
        <p className="flex flex-wrap items-center gap-x-3 gap-y-1 text-base font-semibold">
          {documentName(doc)}
          <StatusBadge {...state} className="text-[13px]" />
        </p>
        {facts && <p className="mt-0.5 text-[15px] tabular-nums text-muted-foreground">{facts}</p>}
        {agency && <p className="mt-0.5 text-[15px] text-muted-foreground">{agency}</p>}
        {history && <p className="mt-0.5 text-sm text-muted-foreground">{history}</p>}
        {doc.rejectReason && <p className="mt-0.5 text-[15px] text-[var(--status-danger-fg)]">{doc.rejectReason}</p>}
      </div>
      {uploadable ? (
        <button type="button" onClick={onUpload} aria-label={`Tải lên ${documentName(doc)}`} className={BUTTON_PRIMARY}>
          Tải lên
        </button>
      ) : (
        doc.fileUrl && (
          <FileLink url={doc.fileUrl} className={LINK}>
            Xem tệp
          </FileLink>
        )
      )}
    </li>
  );
}
