"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Modal } from "@/components/ui/modal";
import type { DocumentActionDialogProps } from "@/interfaces/document";
import { FIELD, LABEL } from "@/lib/figma-classes";
import { DOC_TYPE_LABELS } from "@/lib/format";
import { managerService } from "@/services";

export function DocumentUploadDialog({ doc, horseName, busy, onSubmit, onClose }: DocumentActionDialogProps) {
  const [file, setFile] = useState<File | null>(null);
  const [docNumber, setDocNumber] = useState("");
  const [docTypeOther, setDocTypeOther] = useState("");
  const [issueDate, setIssueDate] = useState("");
  const [expiryDate, setExpiryDate] = useState("");

  return (
    <Modal open onClose={onClose} title="Tải giấy tờ lên" description={`${horseName} · ${DOC_TYPE_LABELS[doc.docType]}`}>
      <form
        className="space-y-3"
        onSubmit={(event) => {
          event.preventDefault();
          if (!file || !docNumber.trim()) return;
          onSubmit(
            () =>
              managerService.uploadDocument(doc.id, {
                file,
                docNumber: docNumber.trim(),
                docTypeOther: docTypeOther.trim() || undefined,
                issueDate: issueDate || undefined,
                expiryDate: expiryDate || undefined,
              }),
            "Đã tải giấy tờ lên",
          );
        }}
      >
        <div className="space-y-1.5 text-xs font-semibold">
          <p>Tệp đính kèm * (PDF, JPG, PNG, tối đa 10 MB)</p>
          {/* Ô mặc định của trình duyệt ghi tiếng Anh nên ẩn đi, vẫn chọn được bằng bàn phím. */}
          <label className={FIELD + " flex cursor-pointer items-center gap-2 focus-within:ring-2 focus-within:ring-ring"}>
            <span>Chọn tệp</span>
            <span className="truncate font-normal text-muted-foreground">{file?.name ?? "Chưa chọn tệp"}</span>
            <input type="file" accept=".pdf,.jpg,.jpeg,.png" aria-label="Tệp đính kèm" className="sr-only" onChange={(e) => setFile(e.target.files?.[0] ?? null)} />
          </label>
        </div>
        <label className={LABEL}>
          Số chứng từ *
          <input required className={FIELD} value={docNumber} onChange={(e) => setDocNumber(e.target.value)} />
        </label>
        {doc.docType === "OTHER" && (
          <label className={LABEL}>
            Mô tả loại giấy tờ
            <input className={FIELD} value={docTypeOther} onChange={(e) => setDocTypeOther(e.target.value)} />
          </label>
        )}
        <div className="grid gap-3 sm:grid-cols-2">
          <label className={LABEL}>
            Ngày cấp
            <input type="date" max={new Date().toISOString().slice(0, 10)} className={FIELD} value={issueDate} onChange={(e) => setIssueDate(e.target.value)} />
          </label>
          <label className={LABEL}>
            Ngày hết hạn
            <input type="date" min={issueDate || undefined} className={FIELD} value={expiryDate} onChange={(e) => setExpiryDate(e.target.value)} />
          </label>
        </div>
        <div className="flex justify-end gap-2.5">
          <Button type="button" variant="outline" onClick={onClose}>
            Đóng
          </Button>
          <Button type="submit" loading={busy} disabled={!file || !docNumber.trim()}>
            Tải lên
          </Button>
        </div>
      </form>
    </Modal>
  );
}
