"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Modal } from "@/components/ui/modal";
import { PlaceSearch } from "@/components/ui/place-search";
import { Select } from "@/components/ui/select";
import type { StopDialogProps } from "@/interfaces/trip";
import { STOP_TYPE_LABELS, toLocalInput } from "@/lib/trip-rules";
import type { StopType } from "@/types/trip";

export function StopDialog({ stop, initial, used, busy, onClose, onSave }: StopDialogProps) {
  const from = stop ?? initial;
  const [type, setType] = useState<StopType | "">(from?.stopType ?? "");
  const [custom, setCustom] = useState(stop?.customTypeName ?? "");
  const [name, setName] = useState(from?.locationName ?? "");
  const [arrival, setArrival] = useState(toLocalInput(from?.plannedArrival));
  const [departure, setDeparture] = useState(toLocalInput(from?.plannedDeparture));
  const [position, setPosition] = useState(from?.latitude != null && from.longitude != null ? `${from.latitude.toFixed(5)}, ${from.longitude.toFixed(5)}` : "");

  return (
    <Modal open onClose={onClose} title={stop ? "Sửa điểm dừng" : "Thêm điểm dừng"}>
      <form
        className="space-y-3"
        onSubmit={(event) => {
          event.preventDefault();
          if (!type) return;
          const [latitude, longitude] = position ? position.split(",").map(Number) : [null, null];
          onSave({
            stopType: type,
            customTypeName: type === "OTHER" ? custom.trim() : null,
            locationName: name.trim(),
            cityId: stop?.cityId ?? null,
            latitude,
            longitude,
            plannedArrival: new Date(arrival).toISOString(),
            plannedDeparture: departure && type !== "DESTINATION" ? new Date(departure).toISOString() : null,
          });
        }}
      >
        <PlaceSearch
          label="Tìm địa điểm"
          onPick={(place) => {
            setName(place.name);
            setPosition(`${place.latitude.toFixed(5)}, ${place.longitude.toFixed(5)}`);
          }}
        />
        <Select
          label="Loại điểm dừng"
          required
          value={type}
          onChange={(e) => setType(e.target.value as StopType)}
          options={[{ value: "", label: "Chọn loại" }, ...Object.entries(STOP_TYPE_LABELS).map(([value, label]) => ({
            value,
            label,
            disabled: (value === "ORIGIN" || value === "DESTINATION") && value !== from?.stopType && used.includes(value),
          }))]}
        />
        {type === "OTHER" && <Input label="Tên loại" required maxLength={100} value={custom} onChange={(e) => setCustom(e.target.value)} />}
        <Input label="Tên địa điểm" required maxLength={255} value={name} onChange={(e) => setName(e.target.value)} />
        <div className="grid gap-3 sm:grid-cols-2">
          <Input label="Giờ đến dự kiến" type="datetime-local" required value={arrival} onChange={(e) => setArrival(e.target.value)} />
          {type !== "DESTINATION" && (
            <Input label="Giờ rời dự kiến" type="datetime-local" min={arrival} value={departure} onChange={(e) => setDeparture(e.target.value)} />
          )}
        </div>
        <Input
          label="Vĩ độ, kinh độ"
          // Điểm mới thiếu tọa độ sẽ không hiện trên bản đồ.
          required={!stop}
          placeholder="49.0097, 2.5479"
          // Vĩ độ -90..90, kinh độ -180..180.
          pattern="\s*-?([0-8]?\d(\.\d+)?|90(\.0+)?)\s*,\s*-?((1[0-7]\d|\d{1,2})(\.\d+)?|180(\.0+)?)\s*"
          title="Ví dụ: 49.0097, 2.5479"
          value={position}
          onChange={(e) => setPosition(e.target.value)}
        />
        <div className="flex justify-end gap-2.5">
          <Button type="button" variant="outline" onClick={onClose}>
            Hủy bỏ
          </Button>
          <Button type="submit" loading={busy}>
            Lưu điểm dừng
          </Button>
        </div>
      </form>
    </Modal>
  );
}
