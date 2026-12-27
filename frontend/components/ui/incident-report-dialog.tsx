"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Modal } from "@/components/ui/modal";
import { Select } from "@/components/ui/select";
import { Textarea } from "@/components/ui/textarea";
import { useAsync } from "@/hooks";
import type { IncidentReportDialogProps } from "@/interfaces/incident";
import { INCIDENT_TYPE_LABELS, SEVERITY_META } from "@/lib/format";
import { fileService, orderService } from "@/services";
import { toast } from "@/stores/toast-store";
import type { IncidentType, Severity } from "@/types/manager";

// Hai loại này hệ thống tự phát hiện, không báo tay được.
const AUTOMATIC: IncidentType[] = ["ROUTE_DEVIATION", "UNEXPECTED_STOP"];

export function IncidentReportDialog({ trips, busy, onClose, onSave }: IncidentReportDialogProps) {
  const [tripId, setTripId] = useState(trips.length === 1 ? trips[0].id : "");
  const [type, setType] = useState<IncidentType | "">("");
  const [severity, setSeverity] = useState<Severity | "">("");
  const [description, setDescription] = useState("");
  const [horseId, setHorseId] = useState("");
  const [position, setPosition] = useState("");
  const [photo, setPhoto] = useState<File | null>(null);
  const [uploading, setUploading] = useState(false);
  const trip = trips.find((item) => item.id === tripId);
  const order = useAsync(async () => (trip ? orderService.get(trip.orderId) : null), trip?.orderId ?? "");
  const horses = order.data && order.data.id === trip?.orderId ? order.data.horses : [];

  async function submit() {
    if (!trip || !type || !severity) return;
    const [latitude, longitude] = position ? position.split(",").map(Number) : [null, null];
    setUploading(true);
    try {
      const photoUrl = photo ? (await fileService.upload(photo, "IMAGE")).url : null;
      const horse = horses.find((item) => item.horseId === horseId);
      onSave(
        trip,
        { incidentType: type, severity, description: description.trim(), horseId: horse?.horseId ?? null, latitude, longitude, photoUrl },
        horse?.horseName ?? null,
      );
    } catch (failure) {
      toast.error("Không tải được ảnh", failure instanceof Error ? failure.message : undefined);
    } finally {
      setUploading(false);
    }
  }

  return (
    <Modal open onClose={onClose} title="Báo cáo sự cố">
      <form
        className="space-y-3"
        onSubmit={(event) => {
          event.preventDefault();
          void submit();
        }}
      >
        <Select
          label="Chuyến gặp sự cố"
          required
          value={tripId}
          onChange={(e) => setTripId(e.target.value)}
          options={[
            { value: "", label: trips.length ? "Chọn chuyến" : "Không có chuyến đang chạy" },
            ...trips.map((item) => ({ value: item.id, label: `${item.orderCode} · Chuyến ${item.sequenceNo} · ${item.vehicle.codeOrPlate}` })),
          ]}
        />
        <div className="grid gap-3 sm:grid-cols-2">
          <Select
            label="Loại sự cố"
            required
            value={type}
            onChange={(e) => setType(e.target.value as IncidentType)}
            options={[
              { value: "", label: "Chọn loại" },
              ...Object.entries(INCIDENT_TYPE_LABELS)
                .filter(([value]) => !AUTOMATIC.includes(value as IncidentType))
                .map(([value, label]) => ({ value, label })),
            ]}
          />
          <Select
            label="Mức độ"
            required
            value={severity}
            onChange={(e) => setSeverity(e.target.value as Severity)}
            options={[{ value: "", label: "Chọn mức độ" }, ...Object.entries(SEVERITY_META).map(([value, meta]) => ({ value, label: meta.label }))]}
          />
        </div>
        <Textarea label="Mô tả sự cố" required rows={3} minLength={10} maxLength={2000} value={description} onChange={(e) => setDescription(e.target.value)} />
        <Select
          label="Ngựa liên quan"
          required={type === "HORSE_MEDICAL"}
          value={horseId}
          onChange={(e) => setHorseId(e.target.value)}
          options={[{ value: "", label: "Không có" }, ...horses.map((item) => ({ value: item.horseId, label: item.horseName }))]}
        />
        <Input
          label="Vĩ độ, kinh độ"
          placeholder="10.8231, 106.6297"
          pattern="\s*-?([0-8]?\d(\.\d+)?|90(\.0+)?)\s*,\s*-?((1[0-7]\d|\d{1,2})(\.\d+)?|180(\.0+)?)\s*"
          title="Ví dụ: 10.8231, 106.6297"
          value={position}
          onChange={(e) => setPosition(e.target.value)}
        />
        <Input label="Ảnh minh chứng" type="file" accept="image/jpeg,image/png" onChange={(e) => setPhoto(e.target.files?.[0] ?? null)} />
        <div className="flex justify-end gap-2.5">
          <Button type="button" variant="outline" onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={busy || uploading} disabled={!trip || description.trim().length < 10}>
            Gửi báo cáo sự cố
          </Button>
        </div>
      </form>
    </Modal>
  );
}
