"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { Modal } from "@/components/ui/modal";
import { SwitchRow } from "@/components/ui/switch-row";
import type { CountryDialogProps } from "@/interfaces/location";
import { FIELD, LABEL } from "@/lib/figma-classes";
import { managerService } from "@/services";
import { toast } from "@/stores/toast-store";

/** Thêm hoặc sửa một quốc gia. Chỉ render khi cần để lần mở nào cũng lấy đúng dữ liệu. */
export function CountryDialog({ country, onClose, onSaved }: CountryDialogProps) {
  const [form, setForm] = useState({
    isoCode: country?.isoCode ?? "",
    name: country?.name ?? "",
    nameVi: country?.nameVi ?? "",
    homeCountry: country?.homeCountry ?? false,
    partner: country?.partner ?? true,
    active: country?.active ?? true,
  });
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    try {
      await managerService.saveCountry(country?.id ?? null, form);
      toast.success(country ? "Đã lưu quốc gia" : "Đã thêm quốc gia");
      onSaved();
    } catch (cause) {
      toast.error("Không lưu được", cause instanceof Error ? cause.message : undefined);
      setBusy(false);
    }
  }

  return (
    <Modal open onClose={onClose} title={country ? "Sửa quốc gia" : "Thêm quốc gia"}>
      <form className="space-y-3" onSubmit={(event) => void submit(event)}>
        <div className="grid gap-3 sm:grid-cols-[110px_1fr]">
          <label className={LABEL}>
            Mã ISO *
            <input required pattern="[A-Z]{2}" title="2 chữ cái" maxLength={2} placeholder="SG" className={FIELD} value={form.isoCode} onChange={(e) => setForm({ ...form, isoCode: e.target.value.toUpperCase() })} />
          </label>
          <label className={LABEL}>
            Tên tiếng Việt
            <input maxLength={100} className={FIELD} value={form.nameVi} onChange={(e) => setForm({ ...form, nameVi: e.target.value })} />
          </label>
        </div>
        <label className={LABEL}>
          Tên tiếng Anh *
          <input required maxLength={100} className={FIELD} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
        </label>
        <SwitchRow label="Quốc gia gốc" checked={form.homeCountry} onChange={(homeCountry) => setForm({ ...form, homeCountry })} />
        <SwitchRow label="Đối tác vận chuyển" checked={form.partner} onChange={(partner) => setForm({ ...form, partner })} />
        {country && <SwitchRow label="Đang hoạt động" checked={form.active} onChange={(active) => setForm({ ...form, active })} />}
        <div className="flex justify-end gap-2.5">
          <Button type="button" variant="outline" onClick={onClose}>
            Đóng
          </Button>
          <Button type="submit" loading={busy}>
            {country ? "Lưu" : "Thêm quốc gia"}
          </Button>
        </div>
      </form>
    </Modal>
  );
}
