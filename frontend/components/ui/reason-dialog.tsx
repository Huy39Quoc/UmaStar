"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Modal } from "@/components/ui/modal";
import type { ReasonDialogProps } from "@/interfaces/incident";

/** Hộp thoại hỏi lý do / ghi chú bắt buộc. Chỉ render khi cần để lần mở nào cũng bắt đầu trống. */
export function ReasonDialog({ title, label, confirmLabel, destructive, busy, maxLength = 1000, onClose, onConfirm }: ReasonDialogProps) {
  const [text, setText] = useState("");

  return (
    <Modal open onClose={onClose} title={title}>
      <form
        className="space-y-3"
        onSubmit={(event) => {
          event.preventDefault();
          if (text.trim()) onConfirm(text.trim());
        }}
      >
        <Input label={label} required maxLength={maxLength} value={text} onChange={(event) => setText(event.target.value)} />
        <div className="flex justify-end gap-2.5">
          <Button type="button" variant="outline" onClick={onClose}>
            Đóng
          </Button>
          <Button type="submit" variant={destructive ? "destructive" : "primary"} loading={busy} disabled={!text.trim()}>
            {confirmLabel}
          </Button>
        </div>
      </form>
    </Modal>
  );
}
