"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Modal } from "@/components/ui/modal";
import { Textarea } from "@/components/ui/textarea";
import type { RouteChangeDialogProps } from "@/interfaces/incident";
import { toLocalInput } from "@/lib/trip-rules";

export function RouteChangeDialog({ currency, busy, onClose, onSave }: RouteChangeDialogProps) {
  const [reason, setReason] = useState("");
  const [route, setRoute] = useState("");
  const [cost, setCost] = useState("");
  const [eta, setEta] = useState("");
  const [now] = useState(() => toLocalInput(new Date().toISOString()));

  return (
    <Modal open onClose={onClose} title="Đề xuất đổi lộ trình">
      <form
        className="space-y-3"
        onSubmit={(event) => {
          event.preventDefault();
          if (!reason.trim() || !route.trim()) return;
          onSave({ reason: reason.trim(), newRouteSummary: route.trim(), extraCost: Number(cost || 0), newEta: new Date(eta).toISOString() });
        }}
      >
        <Textarea label="Lý do thay đổi" required rows={2} maxLength={2000} value={reason} onChange={(e) => setReason(e.target.value)} />
        <Textarea label="Lộ trình mới" required rows={2} maxLength={2000} value={route} onChange={(e) => setRoute(e.target.value)} />
        <div className="grid gap-3 sm:grid-cols-2">
          <Input label={`Chi phí phát sinh (${currency})`} type="number" min={0} step="0.01" value={cost} onChange={(e) => setCost(e.target.value)} />
          <Input label="Giờ đến mới" type="datetime-local" required min={now} value={eta} onChange={(e) => setEta(e.target.value)} />
        </div>
        <div className="flex justify-end gap-2.5">
          <Button type="button" variant="outline" onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={busy}>
            Gửi Manager duyệt
          </Button>
        </div>
      </form>
    </Modal>
  );
}
