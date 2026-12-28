"use client";

import { useState, type FormEvent } from "react";
import { FileUp } from "lucide-react";
import { ApiError } from "@/api/client";
import { validateUploadFile } from "@/api/files";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Modal } from "@/components/ui/modal";
import type { UploadDocumentDialogProps } from "@/interfaces/customer";
import { FIELD } from "@/lib/customer-classes";
import { documentName, formatDate } from "@/lib/format";
import { customerService } from "@/services";
import { toast } from "@/stores/toast-store";

export function UploadDocumentDialog({ doc, horseName, validUntil, onClose, onDone }: UploadDocumentDialogProps) {
  const [file, setFile] = useState<File | null>(null);
  const [issueDate, setIssueDate] = useState("");
  const [fileError, setFileError] = useState<string | null>(null);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [busy, setBusy] = useState(false);
  // Máy chủ so ngày cấp với ngày UTC.
  const [today] = useState(() => new Date().toISOString().slice(0, 10));

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const text = (name: string) => String(form.get(name) ?? "").trim() || undefined;
    if (!file) return setFileError("Chọn tệp giấy tờ.");
    setBusy(true);
    setErrors({});
    try {
      await customerService.uploadDocument(doc.id, {
        file,
        docNumber: text("docNumber") ?? "",
        issueDate: issueDate || undefined,
        expiryDate: text("expiryDate"),
        docTypeOther: text("docTypeOther"),
      });
      toast.success(`Đã nộp ${documentName(doc).toLowerCase()}`);
      onDone();
    } catch (cause) {
      if (cause instanceof ApiError && cause.errors) setErrors(cause.errors);
      toast.error("Chưa tải lên được", cause instanceof Error ? cause.message : undefined);
      setBusy(false);
    }
  }

  return (
    <Modal open onClose={onClose} closeOnBackdrop={false} title={documentName(doc)} description={horseName}>
      <form onSubmit={(event) => void submit(event)} className="grid gap-4 sm:grid-cols-2">
        {doc.rejectReason && <p className="border-l-4 border-[var(--status-danger-fg)] pl-4 text-[15px] leading-relaxed sm:col-span-2">{doc.rejectReason}</p>}
        <div className="sm:col-span-2">
          <label className="flex min-h-[92px] cursor-pointer items-center gap-4 rounded-[10px] border border-dashed border-foreground/40 px-5 focus-within:ring-2 focus-within:ring-ring hover:border-foreground">
            <FileUp className="h-6 w-6 shrink-0" aria-hidden="true" />
            <span className="min-w-0">
              <span className="block truncate text-base font-semibold">{file?.name ?? "Chọn tệp giấy tờ"}</span>
              <span className="block text-sm text-muted-foreground">PDF, JPG hoặc PNG, tối đa 10 MB</span>
            </span>
            <input
              type="file"
              accept=".pdf,.jpg,.jpeg,.png"
              className="sr-only"
              aria-label="Tệp giấy tờ"
              onChange={(event) => {
                const chosen = event.target.files?.[0];
                if (!chosen) return;
                const invalid = validateUploadFile(chosen, "DOCUMENT");
                setFileError(invalid);
                setFile(invalid ? null : chosen);
              }}
            />
          </label>
          {fileError && (
            <p role="alert" className="mt-1.5 text-sm text-[var(--status-danger-fg)]">
              {fileError}
            </p>
          )}
        </div>
        <div className="sm:col-span-2">
          <Input name="docNumber" label="Số giấy tờ" required maxLength={100} className={FIELD} defaultValue={doc.docNumber ?? ""} error={errors.docNumber} />
        </div>
        {doc.docType === "OTHER" && (
          <div className="sm:col-span-2">
            <Input name="docTypeOther" label="Đây là giấy gì" required maxLength={150} className={FIELD} defaultValue={doc.docTypeOther ?? ""} error={errors.docTypeOther} />
          </div>
        )}
        <Input type="date" label="Ngày cấp" max={today} className={FIELD} value={issueDate} onChange={(event) => setIssueDate(event.target.value)} error={errors.issueDate} />
        <Input
          name="expiryDate"
          type="date"
          label="Ngày hết hạn"
          min={validUntil}
          hint={`Phải còn hạn tới ${formatDate(validUntil)}`}
          className={FIELD}
          defaultValue={doc.expiryDate ?? ""}
          error={errors.expiryDate}
        />
        <div className="flex flex-wrap justify-end gap-2.5 sm:col-span-2">
          <Button size="lg" variant="outline" onClick={onClose} disabled={busy}>
            Đóng
          </Button>
          <Button size="lg" type="submit" loading={busy}>
            Tải lên
          </Button>
        </div>
      </form>
    </Modal>
  );
}
