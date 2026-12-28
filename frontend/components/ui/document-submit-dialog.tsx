"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Modal } from "@/components/ui/modal";
import type { DocumentActionDialogProps } from "@/interfaces/document";
import { FIELD, LABEL } from "@/lib/figma-classes";
import { AGENCY_LABELS, documentName } from "@/lib/format";
import { managerService } from "@/services";
import type { DocumentAgency } from "@/types/manager";

export function DocumentSubmitDialog({ doc, horseName, busy, onSubmit, onClose }: DocumentActionDialogProps) {
  const [agency, setAgency] = useState("");
  const [refNo, setRefNo] = useState("");

  return (
    <Modal open onClose={onClose} title="Nộp cơ quan chức năng" description={`${horseName} · ${documentName(doc)} · ${doc.docNumber ?? ""}`}>
      <form
        className="space-y-3"
        onSubmit={(event) => {
          event.preventDefault();
          if (!agency || !refNo.trim()) return;
          onSubmit(() => managerService.submitDocument(doc.id, agency as DocumentAgency, refNo.trim()), "Đã nộp cơ quan chức năng");
        }}
      >
        <label className={LABEL}>
          Cơ quan tiếp nhận *
          <select required className={FIELD} value={agency} onChange={(e) => setAgency(e.target.value)}>
            <option value="">Chọn cơ quan</option>
            {Object.entries(AGENCY_LABELS).map(([value, label]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>
        </label>
        <label className={LABEL}>
          Mã hồ sơ cơ quan cấp *
          <input required maxLength={100} className={FIELD} value={refNo} onChange={(e) => setRefNo(e.target.value)} />
        </label>
        <div className="flex justify-end gap-2.5">
          <Button type="button" variant="outline" onClick={onClose}>
            Đóng
          </Button>
          <Button type="submit" loading={busy} disabled={!agency || !refNo.trim()}>
            Xác nhận nộp
          </Button>
        </div>
      </form>
    </Modal>
  );
}
