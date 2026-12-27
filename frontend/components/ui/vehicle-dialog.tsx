"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Modal } from "@/components/ui/modal";
import { Select } from "@/components/ui/select";
import type { VehicleDialogProps } from "@/interfaces/trip";
import { VEHICLE_STATUS_META, VEHICLE_TYPE_LABELS } from "@/lib/format";
import type { VehicleStatus, VehicleType } from "@/types/domain";

export function VehicleDialog({ vehicle, busy, onClose, onSave, onDelete }: VehicleDialogProps) {
  const [type, setType] = useState<VehicleType | "">(vehicle?.vehicleType ?? "");
  const [code, setCode] = useState(vehicle?.codeOrPlate ?? "");
  const [carrier, setCarrier] = useState(vehicle?.carrierName ?? "");
  const [capacity, setCapacity] = useState(String(vehicle?.capacityHorses ?? ""));
  const [status, setStatus] = useState<VehicleStatus>(vehicle?.status ?? "AVAILABLE");
  // Đang vận hành do chuyến đặt, không đổi tay được.
  const inUse = vehicle?.status === "IN_USE";

  return (
    <Modal open onClose={onClose} title={vehicle ? `Phương tiện ${vehicle.codeOrPlate}` : "Thêm phương tiện"}>
      <form
        className="space-y-3"
        onSubmit={(event) => {
          event.preventDefault();
          if (!type || !code.trim()) return;
          onSave({ vehicleType: type, codeOrPlate: code.trim(), capacityHorses: Number(capacity), carrierName: carrier.trim() || null, status });
        }}
      >
        <Select
          label="Loại phương tiện"
          required
          value={type}
          onChange={(e) => setType(e.target.value as VehicleType)}
          options={[{ value: "", label: "Chọn loại" }, ...Object.entries(VEHICLE_TYPE_LABELS).map(([value, label]) => ({ value, label }))]}
        />
        <div className="grid gap-3 sm:grid-cols-2">
          <Input label="Biển số / Mã khoang" required maxLength={50} value={code} onChange={(e) => setCode(e.target.value)} />
          <Input label="Nhà vận chuyển" maxLength={200} value={carrier} onChange={(e) => setCarrier(e.target.value)} />
          <Input label="Sức chứa (ngựa)" type="number" required min={1} step={1} value={capacity} onChange={(e) => setCapacity(e.target.value)} />
          {vehicle && (
            <Select
              label="Trạng thái"
              disabled={inUse}
              value={status}
              onChange={(e) => setStatus(e.target.value as VehicleStatus)}
              options={(inUse ? (["IN_USE"] as const) : (["AVAILABLE", "MAINTENANCE"] as const)).map((value) => ({
                value,
                label: VEHICLE_STATUS_META[value].label,
              }))}
            />
          )}
        </div>
        <div className="flex flex-wrap justify-between gap-2.5">
          {vehicle && !inUse ? (
            <Button type="button" variant="destructive" onClick={onDelete}>
              Xóa phương tiện
            </Button>
          ) : (
            <span />
          )}
          <div className="flex gap-2.5">
            <Button type="button" variant="outline" onClick={onClose}>
              Hủy
            </Button>
            <Button type="submit" loading={busy}>
              Lưu
            </Button>
          </div>
        </div>
      </form>
    </Modal>
  );
}
