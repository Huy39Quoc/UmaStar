"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { ConfirmDialog, Modal } from "@/components/ui/modal";
import { SwitchRow } from "@/components/ui/switch-row";
import { Textarea } from "@/components/ui/textarea";
import { useAsync } from "@/hooks";
import type { RegulationDialogProps } from "@/interfaces/regulation";
import { FIELD, LABEL } from "@/lib/figma-classes";
import { DOC_TYPE_LABELS, formatDateTime, REQUIREMENT_TYPE_LABELS } from "@/lib/format";
import { hasDuplicate } from "@/lib/regulation-rules";
import { managerService } from "@/services";
import { toast } from "@/stores/toast-store";
import type { DocType, RequirementType } from "@/types/domain";

const DOC_TYPES: DocType[] = ["HORSE_PASSPORT", "VACCINATION_CERT", "HEALTH_CERT", "EXPORT_PERMIT", "IMPORT_PERMIT", "OTHER"];

/** Thêm hoặc sửa một quy định. Chỉ render khi cần để lần mở nào cũng lấy đúng dữ liệu. */
export function RegulationDialog({ regulation, existing, onClose, onSaved }: RegulationDialogProps) {
  const [form, setForm] = useState({
    countryId: regulation?.countryId ?? "",
    cityId: regulation?.cityId ?? "",
    checkpointName: regulation?.checkpointName ?? "",
    requirementType: regulation?.requirementType ?? "",
    description: regulation?.description ?? "",
    requiredDocTypes: regulation?.requiredDocTypes ?? [],
    quarantineDays: regulation?.quarantineDays?.toString() ?? "",
    effectiveDate: regulation?.effectiveDate ?? "",
    active: regulation?.active ?? true,
  });
  const [busy, setBusy] = useState(false);
  const [confirming, setConfirming] = useState(false);
  const countries = useAsync(managerService.placeCountries, "place-countries");
  const cities = useAsync(() => (form.countryId ? managerService.placeCities(form.countryId) : Promise.resolve([])), form.countryId);

  // Quốc gia / thành phố đã ngừng hoạt động vẫn phải giữ được khi sửa quy định cũ.
  const countryOptions = [...(countries.data ?? [])];
  if (regulation && !countryOptions.some((c) => c.id === regulation.countryId)) {
    countryOptions.push({ id: regulation.countryId, name: regulation.countryName });
  }
  const cityOptions = cities.loading ? [] : [...(cities.data ?? [])];
  if (regulation?.cityId && regulation.countryId === form.countryId && !cityOptions.some((c) => c.id === regulation.cityId)) {
    cityOptions.push({ id: regulation.cityId, name: regulation.cityName ?? "" });
  }

  function submit(event: FormEvent) {
    event.preventDefault();
    if (form.requiredDocTypes.length === 0) return void toast.error("Chọn ít nhất một loại giấy tờ");
    if (form.active && hasDuplicate(existing, { ...form, id: regulation?.id })) return setConfirming(true);
    void save();
  }

  async function save() {
    setBusy(true);
    try {
      await managerService.saveRegulation(regulation?.id ?? null, {
        ...form,
        requirementType: form.requirementType as RequirementType,
        cityId: form.cityId || null,
        checkpointName: form.checkpointName.trim() || null,
        description: form.description.trim() || null,
        quarantineDays: form.quarantineDays === "" ? null : Number(form.quarantineDays),
        effectiveDate: form.effectiveDate || null,
      });
      toast.success(regulation ? "Đã lưu quy định" : "Đã thêm quy định");
      onSaved();
    } catch (cause) {
      toast.error("Không lưu được", cause instanceof Error ? cause.message : undefined);
      setBusy(false);
      setConfirming(false);
    }
  }

  // Thay hộp thoại nhập bằng hộp xác nhận; nội dung đã nhập vẫn giữ khi quay lại.
  if (confirming) {
    return (
      <ConfirmDialog
        open
        onClose={() => setConfirming(false)}
        onConfirm={() => save()}
        title="Đã có quy định trùng"
        description="Một quy định cùng nơi áp dụng và loại yêu cầu đang có hiệu lực. Vẫn lưu?"
        confirmLabel="Vẫn lưu"
        cancelLabel="Quay lại"
        variant="primary"
        loading={busy}
      />
    );
  }

  return (
    <Modal
      open
      onClose={onClose}
      size="xl"
      title={regulation ? "Sửa quy định" : "Thêm quy định"}
      description={regulation?.updatedByName ? `Cập nhật gần nhất: ${regulation.updatedByName} · ${formatDateTime(regulation.updatedAt)}` : undefined}
    >
      <form className="grid gap-x-6 gap-y-3 sm:grid-cols-2" onSubmit={submit}>
        <div className="space-y-3">
          <label className={LABEL}>
            Quốc gia áp dụng *
            <select required className={FIELD} value={form.countryId} onChange={(e) => setForm({ ...form, countryId: e.target.value, cityId: "" })}>
              <option value="">Chọn quốc gia</option>
              {countryOptions.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.nameVi ?? c.name}
                </option>
              ))}
            </select>
          </label>
          <label className={LABEL}>
            Thành phố áp dụng
            <select className={FIELD} value={form.cityId} disabled={!form.countryId} onChange={(e) => setForm({ ...form, cityId: e.target.value })}>
              <option value="">Toàn quốc</option>
              {cityOptions.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.nameVi ?? c.name}
                </option>
              ))}
            </select>
          </label>
          <label className={LABEL}>
            Cửa khẩu / Trạm kiểm dịch / Sân bay
            <input maxLength={200} className={FIELD} value={form.checkpointName} onChange={(e) => setForm({ ...form, checkpointName: e.target.value })} />
          </label>
          <label className={LABEL}>
            Loại yêu cầu *
            <select required className={FIELD} value={form.requirementType} onChange={(e) => setForm({ ...form, requirementType: e.target.value })}>
              <option value="">Chọn loại</option>
              {Object.entries(REQUIREMENT_TYPE_LABELS).map(([value, label]) => (
                <option key={value} value={value}>
                  {label}
                </option>
              ))}
            </select>
          </label>
          <div className="grid gap-3 sm:grid-cols-2">
            <label className={LABEL}>
              Số ngày cách ly
              <input type="number" min={0} step={1} className={FIELD} value={form.quarantineDays} onChange={(e) => setForm({ ...form, quarantineDays: e.target.value })} />
            </label>
            <label className={LABEL}>
              Ngày hiệu lực
              <input type="date" className={FIELD} value={form.effectiveDate} onChange={(e) => setForm({ ...form, effectiveDate: e.target.value })} />
            </label>
          </div>
          {regulation && <SwitchRow label="Đang áp dụng" checked={form.active} onChange={(active) => setForm({ ...form, active })} />}
        </div>
        <div className="space-y-3">
          <fieldset className="space-y-1.5">
            <legend className="mb-1.5 text-xs font-semibold">Giấy tờ bắt buộc *</legend>
            {DOC_TYPES.map((type) => (
              <label key={type} className="flex h-[34px] items-center gap-2.5 rounded-lg border border-input px-3 text-xs font-medium">
                <input
                  type="checkbox"
                  checked={form.requiredDocTypes.includes(type)}
                  onChange={(e) =>
                    setForm({
                      ...form,
                      requiredDocTypes: e.target.checked ? [...form.requiredDocTypes, type] : form.requiredDocTypes.filter((t) => t !== type),
                    })
                  }
                />
                {DOC_TYPE_LABELS[type]}
              </label>
            ))}
          </fieldset>
          <label className={LABEL}>
            Mô tả hướng dẫn cho khách hàng
            <Textarea maxLength={5000} rows={3} className="!rounded-lg !text-xs font-normal" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
          </label>
        </div>
        <div className="flex justify-end gap-2.5 sm:col-span-2">
          <Button type="button" variant="outline" onClick={onClose}>
            Đóng
          </Button>
          <Button type="submit" loading={busy}>
            {regulation ? "Lưu" : "Thêm quy định"}
          </Button>
        </div>
      </form>
    </Modal>
  );
}
