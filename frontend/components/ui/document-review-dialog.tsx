"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Modal } from "@/components/ui/modal";
import type { DocumentActionDialogProps } from "@/interfaces/document";
import { FIELD, LABEL } from "@/lib/figma-classes";
import { DOC_TYPE_LABELS } from "@/lib/format";
import { managerService } from "@/services";

export function DocumentReviewDialog({ doc, horseName, busy, onSubmit, onClose }: DocumentActionDialogProps) {
  const [decision, setDecision] = useState("");
  const [reason, setReason] = useState("");
  const rejecting = decision === "REJECTED";
  const ready = decision !== "" && (!rejecting || reason.trim() !== "");

  return (
    <Modal open onClose={onClose} title="Ghi kết quả thẩm định" description={`${horseName} · ${DOC_TYPE_LABELS[doc.docType]} · ${doc.agencyRefNo ?? ""}`}>
      <form
        className="space-y-3"
        onSubmit={(event) => {
          event.preventDefault();
          if (!ready) return;
          onSubmit(() => managerService.reviewDocument(doc.id, rejecting ? reason.trim() : null), rejecting ? "Đã từ chối giấy tờ" : "Đã duyệt giấy tờ");
        }}
      >
        <label className={LABEL}>
          Kết quả *
          <select required className={FIELD} value={decision} onChange={(e) => setDecision(e.target.value)}>
            <option value="">Chọn kết quả</option>
            <option value="APPROVED">Đạt</option>
            <option value="REJECTED">Từ chối, yêu cầu bổ sung</option>
          </select>
        </label>
        {rejecting && (
          <label className={LABEL}>
            Lý do từ chối *
            <input required maxLength={500} className={FIELD} value={reason} onChange={(e) => setReason(e.target.value)} />
          </label>
        )}
        <div className="flex justify-end gap-2.5">
          <Button type="button" variant="outline" onClick={onClose}>
            Đóng
          </Button>
          <Button type="submit" variant={rejecting ? "destructive" : "primary"} loading={busy} disabled={!ready}>
            Lưu kết quả
          </Button>
        </div>
      </form>
    </Modal>
  );
}
