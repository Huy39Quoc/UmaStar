"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Modal } from "@/components/ui/modal";
import { Select } from "@/components/ui/select";
import { Textarea } from "@/components/ui/textarea";
import type { StatusLogDialogProps } from "@/interfaces/trip";
import { loggableStops, toLocalInput } from "@/lib/trip-rules";
import { fileService } from "@/services";
import { toast } from "@/stores/toast-store";
import type { StatusLogInput } from "@/types/trip";

export function StatusLogDialog({ stops, actualStart, busy, onClose, onSave }: StatusLogDialogProps) {
  const options = loggableStops(stops);
  const [status, setStatus] = useState<StatusLogInput["status"]>(options.ARRIVED_STOP.length ? "ARRIVED_STOP" : "CUSTOMS_CLEARED");
  const [stopId, setStopId] = useState("");
  const [now] = useState(() => new Date().toISOString());
  const [time, setTime] = useState(toLocalInput(now));
  const [note, setNote] = useState("");
  const [photo, setPhoto] = useState<File | null>(null);
  const [uploading, setUploading] = useState(false);
  const stop = options[status].find((item) => item.id === stopId) ?? options[status][0];
  const dayAgo = new Date(Date.parse(now) - 86_400_000).toISOString();
  // Không ghi trước giờ xuất phát, giờ đến điểm trước (hoặc chính điểm đó khi thông quan) và quá 24 giờ.
  const reached = stops.flatMap((item) => (stop && item.sequenceNo <= stop.sequenceNo && item.actualArrival ? [item.actualArrival] : []));
  const earliest = Math.max(...[dayAgo, ...(actualStart ? [actualStart] : []), ...reached].map(Date.parse));

  async function submit() {
    if (!stop) return;
    setUploading(true);
    try {
      const photoUrl = photo ? (await fileService.upload(photo, "IMAGE")).url : null;
      // Ô nhập chỉ có phút: cùng phút với mốc trước thì lấy đúng giờ mốc đó, nếu không máy chủ coi là ghi lùi.
      const reportedAt = new Date(Math.max(Date.parse(time), earliest)).toISOString();
      onSave({ stopId: stop.id, status, reportedAt, note: note.trim(), photoUrl });
    } catch (failure) {
      toast.error("Không tải được ảnh", failure instanceof Error ? failure.message : undefined);
    } finally {
      setUploading(false);
    }
  }

  return (
    <Modal open onClose={onClose} title="Ghi mốc thay tổ hiện trường">
      <form
        className="space-y-3"
        onSubmit={(event) => {
          event.preventDefault();
          void submit();
        }}
      >
        <Select
          label="Loại sự kiện"
          required
          value={status}
          onChange={(e) => setStatus(e.target.value as StatusLogInput["status"])}
          options={[
            { value: "ARRIVED_STOP", label: "Đã đến điểm dừng", disabled: !options.ARRIVED_STOP.length },
            { value: "CUSTOMS_CLEARED", label: "Đã thông quan", disabled: !options.CUSTOMS_CLEARED.length },
          ]}
        />
        <Select
          label="Điểm dừng"
          required
          value={stop?.id ?? ""}
          onChange={(e) => setStopId(e.target.value)}
          options={options[status].map((item) => ({ value: item.id, label: `${item.sequenceNo}. ${item.locationName}` }))}
        />
        <Input
          label="Thời gian ghi nhận"
          type="datetime-local"
          required
          min={toLocalInput(new Date(earliest).toISOString())}
          max={toLocalInput(now)}
          value={time}
          onChange={(e) => setTime(e.target.value)}
        />
        <Textarea label="Ghi chú" required rows={3} maxLength={1000} value={note} onChange={(e) => setNote(e.target.value)} />
        <Input label="Ảnh đính kèm" type="file" accept="image/jpeg,image/png" onChange={(e) => setPhoto(e.target.files?.[0] ?? null)} />
        <div className="flex justify-end gap-2.5">
          <Button type="button" variant="outline" onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={busy || uploading} disabled={!stop || !note.trim()}>
            Ghi nhận mốc
          </Button>
        </div>
      </form>
    </Modal>
  );
}
