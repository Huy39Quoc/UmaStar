"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { Modal } from "@/components/ui/modal";
import { SwitchRow } from "@/components/ui/switch-row";
import type { CityDialogProps } from "@/interfaces/location";
import { FIELD, LABEL } from "@/lib/figma-classes";
import { timezoneOptions } from "@/lib/timezones";
import { managerService } from "@/services";
import { toast } from "@/stores/toast-store";

/** Thêm hoặc sửa một thành phố. Chỉ render khi cần để lần mở nào cũng lấy đúng dữ liệu. */
export function CityDialog({ city, countries, onClose, onSaved }: CityDialogProps) {
  const [form, setForm] = useState({
    countryId: city?.countryId ?? "",
    name: city?.name ?? "",
    nameVi: city?.nameVi ?? "",
    region: city?.region ?? "",
    timezone: city?.timezone ?? "",
    hasAirport: city?.hasAirport ?? true,
    active: city?.active ?? true,
  });
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    try {
      await managerService.saveCity(city?.id ?? null, form);
      toast.success(city ? "Đã lưu thành phố" : "Đã thêm thành phố");
      onSaved();
    } catch (cause) {
      toast.error("Không lưu được", cause instanceof Error ? cause.message : undefined);
      setBusy(false);
    }
  }

  return (
    <Modal open onClose={onClose} title={city ? "Sửa thành phố" : "Thêm thành phố"}>
      <form className="space-y-3" onSubmit={(event) => void submit(event)}>
        <div className="grid gap-3 sm:grid-cols-2">
          <label className={LABEL}>
            Quốc gia *
            <select required disabled={!!city} className={FIELD} value={form.countryId} onChange={(e) => setForm({ ...form, countryId: e.target.value })}>
              <option value="">Chọn quốc gia</option>
              {countries.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.nameVi ?? c.name}
                </option>
              ))}
            </select>
          </label>
          <label className={LABEL}>
            Khu vực / Bang
            <input maxLength={150} className={FIELD} value={form.region} onChange={(e) => setForm({ ...form, region: e.target.value })} />
          </label>
          <label className={LABEL}>
            Tên quốc tế *
            <input required maxLength={150} className={FIELD} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
          </label>
          <label className={LABEL}>
            Tên tiếng Việt
            <input maxLength={150} className={FIELD} value={form.nameVi} onChange={(e) => setForm({ ...form, nameVi: e.target.value })} />
          </label>
        </div>
        <label className={LABEL}>
          Múi giờ *
          <select required className={FIELD} value={form.timezone} onChange={(e) => setForm({ ...form, timezone: e.target.value })}>
            <option value="">Chọn múi giờ</option>
            {timezoneOptions(form.timezone).map((zone) => (
              <option key={zone} value={zone}>
                {zone}
              </option>
            ))}
          </select>
        </label>
        <SwitchRow label="Có sân bay tiếp nhận ngựa" checked={form.hasAirport} onChange={(hasAirport) => setForm({ ...form, hasAirport })} />
        {city && <SwitchRow label="Đang hoạt động" checked={form.active} onChange={(active) => setForm({ ...form, active })} />}
        <div className="flex justify-end gap-2.5">
          <Button type="button" variant="outline" onClick={onClose}>
            Đóng
          </Button>
          <Button type="submit" loading={busy}>
            {city ? "Lưu" : "Thêm thành phố"}
          </Button>
        </div>
      </form>
    </Modal>
  );
}
