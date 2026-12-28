"use client";

import { useState, type FormEvent } from "react";
import { ApiError } from "@/api/client";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Modal } from "@/components/ui/modal";
import { Select } from "@/components/ui/select";
import { Textarea } from "@/components/ui/textarea";
import type { HorseDialogProps } from "@/interfaces/customer";
import { FIELD } from "@/lib/customer-classes";
import { HORSE_SEX_LABELS, toIsoDay } from "@/lib/format";
import { customerService } from "@/services";
import { toast } from "@/stores/toast-store";
import type { HorseSex } from "@/types/manager";

/** Thêm hoặc sửa hồ sơ ngựa. */
export function HorseDialog({ horse, onClose, onDone }: HorseDialogProps) {
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [busy, setBusy] = useState(false);
  const [today] = useState(() => toIsoDay(new Date()));

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const text = (name: string) => String(form.get(name) ?? "").trim();
    const weight = text("weightKg");
    setBusy(true);
    setErrors({});
    try {
      await customerService.saveHorse(horse?.id ?? null, {
        name: text("name"),
        microchipNo: text("microchipNo"),
        passportNo: text("passportNo") || null,
        breed: text("breed") || null,
        sex: (text("sex") as HorseSex) || null,
        birthDate: text("birthDate") || null,
        color: text("color") || null,
        weightKg: weight ? Number(weight) : null,
        healthNotes: text("healthNotes") || null,
      });
      toast.success(horse ? "Đã lưu hồ sơ ngựa" : "Đã đăng ký ngựa");
      onDone();
    } catch (cause) {
      if (cause instanceof ApiError && cause.errors) setErrors(cause.errors);
      toast.error("Chưa lưu được", cause instanceof Error ? cause.message : undefined);
      setBusy(false);
    }
  }

  return (
    <Modal open onClose={onClose} size="lg" closeOnBackdrop={false} title={horse ? `Hồ sơ của ${horse.name}` : "Đăng ký ngựa mới"}>
      <form onSubmit={(event) => void submit(event)} className="grid gap-4 sm:grid-cols-2">
        <Input name="name" label="Tên ngựa" required maxLength={150} className={FIELD} defaultValue={horse?.name} error={errors.name} />
        <Input
          name="microchipNo"
          label="Số microchip"
          required
          inputMode="numeric"
          pattern="[0-9]{15}"
          maxLength={15}
          title="15 chữ số"
          hint="15 chữ số"
          className={FIELD}
          defaultValue={horse?.microchipNo}
          error={errors.microchipNo}
        />
        <Input name="passportNo" label="Số hộ chiếu" maxLength={50} className={FIELD} defaultValue={horse?.passportNo ?? ""} error={errors.passportNo} />
        <Input name="breed" label="Giống" maxLength={100} className={FIELD} defaultValue={horse?.breed ?? ""} error={errors.breed} />
        <Select
          name="sex"
          label="Giới tính"
          className={FIELD}
          defaultValue={horse?.sex ?? ""}
          options={[{ value: "", label: "Chưa rõ" }, ...Object.entries(HORSE_SEX_LABELS).map(([value, label]) => ({ value, label }))]}
          error={errors.sex}
        />
        <Input name="birthDate" type="date" label="Ngày sinh" max={today} className={FIELD} defaultValue={horse?.birthDate ?? ""} error={errors.birthDate} />
        <Input name="color" label="Màu lông" maxLength={50} className={FIELD} defaultValue={horse?.color ?? ""} error={errors.color} />
        <Input name="weightKg" type="number" min={100} max={1000} step="0.01" label="Cân nặng (kg)" className={FIELD} defaultValue={horse?.weightKg ?? ""} error={errors.weightKg} />
        <div className="sm:col-span-2">
          <Textarea name="healthNotes" label="Sức khỏe và chăm sóc" rows={3} maxLength={2000} className="text-base" defaultValue={horse?.healthNotes ?? ""} error={errors.healthNotes} />
        </div>
        <div className="flex flex-wrap justify-end gap-2.5 sm:col-span-2">
          <Button size="lg" variant="outline" onClick={onClose} disabled={busy}>
            Đóng
          </Button>
          <Button size="lg" type="submit" loading={busy}>
            {horse ? "Lưu thay đổi" : "Đăng ký ngựa"}
          </Button>
        </div>
      </form>
    </Modal>
  );
}
