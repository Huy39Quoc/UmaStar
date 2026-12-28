"use client";

import { useState } from "react";
import { HorseDialog } from "@/components/customer/horse-dialog";
import { HorsePortrait } from "@/components/customer/horse-portrait";
import { WorkHeader } from "@/components/customer/work-header";
import { Input } from "@/components/ui/input";
import { LoadState } from "@/components/ui/load-state";
import { ConfirmDialog } from "@/components/ui/modal";
import { useAsync } from "@/hooks";
import { BUTTON_DANGER, BUTTON_PRIMARY, FIELD, LINK, SHEET } from "@/lib/customer-classes";
import { horsePhotos, horseWhereabouts } from "@/lib/customer-horses";
import { formatDate, HORSE_SEX_LABELS } from "@/lib/format";
import { customerService } from "@/services";
import { toast } from "@/stores/toast-store";
import type { Horse } from "@/types/manager";

export default function CustomerHorsesPage() {
  const { data, error, reload } = useAsync(async () => {
    const [horses, orders] = await Promise.all([customerService.horses(), customerService.orders()]);
    return { horses, orders };
  }, "customer-horses");
  const [keyword, setKeyword] = useState("");
  const [editing, setEditing] = useState<Horse | "new" | null>(null);
  const [deleting, setDeleting] = useState<Horse | null>(null);
  const [busy, setBusy] = useState(false);

  const photos = horsePhotos(data?.orders ?? []);
  const shown = (data?.horses ?? []).filter((horse) =>
    [horse.name, horse.microchipNo, horse.passportNo, horse.breed].join(" ").toLowerCase().includes(keyword.trim().toLowerCase()),
  );
  // Ngựa từng đi chuyến nào thì máy chủ giữ lại hồ sơ.
  const deletable = (horse: Horse) => !data?.orders.some((order) => order.horses.some((item) => item.horseId === horse.id));

  async function remove(horse: Horse) {
    setBusy(true);
    try {
      await customerService.deleteHorse(horse.id);
      toast.success(`Đã xóa hồ sơ ${horse.name}`);
      setDeleting(null);
      reload();
    } catch (cause) {
      toast.error("Chưa xóa được", cause instanceof Error ? cause.message : undefined);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className={`${SHEET} pb-14`}>
      <WorkHeader title="Chuồng ngựa">
        <button type="button" onClick={() => setEditing("new")} className={BUTTON_PRIMARY}>
          Đăng ký ngựa
        </button>
      </WorkHeader>
      {!data && <LoadState error={error} onRetry={reload} />}
      {data && data.horses.length > 0 && (
        <div className="border-b border-border pb-5 sm:max-w-sm sm:border-0">
          <Input type="search" aria-label="Tìm ngựa" placeholder="Tìm tên, microchip, hộ chiếu" className={FIELD} value={keyword} onChange={(event) => setKeyword(event.target.value)} />
        </div>
      )}
      {data && !shown.length && (
        <p className="py-10 text-lg text-muted-foreground">{keyword ? "Không có ngựa nào khớp với từ bạn tìm." : "Chuồng đang trống. Đăng ký chú ngựa đầu tiên để đặt chuyến."}</p>
      )}
      <ul className="mt-6 grid gap-x-10 gap-y-12 lg:grid-cols-2">
        {shown.map((horse) => (
          <li key={horse.id} className="grid grid-cols-[112px_minmax(0,1fr)] gap-x-6 sm:grid-cols-[176px_minmax(0,1fr)]">
            <HorsePortrait name={horse.name} photo={photos.get(horse.id)} className="self-start" />
            <div className="min-w-0">
              <h2 className="font-display text-[26px] leading-tight tracking-[-0.015em] sm:text-[30px]">{horse.name}</h2>
              <p className="mt-1 text-base font-medium text-accent-text">{horseWhereabouts(horse.id, data?.orders ?? [])}</p>
              <p className="mt-3 text-base leading-relaxed">
                {[
                  horse.breed,
                  horse.sex && HORSE_SEX_LABELS[horse.sex].toLowerCase(),
                  horse.color && `lông ${horse.color.toLowerCase()}`,
                  horse.birthDate && `sinh ${formatDate(horse.birthDate)}`,
                  horse.weightKg && `${horse.weightKg} kg`,
                ]
                  .filter(Boolean)
                  .join(", ")}
              </p>
              {horse.healthNotes && <p className="mt-1 text-[15px] leading-relaxed text-muted-foreground">{horse.healthNotes}</p>}
              <dl className="mt-3 grid grid-cols-[auto_minmax(0,1fr)] gap-x-4 gap-y-1 text-[15px]">
                <dt className="text-muted-foreground">Microchip</dt>
                <dd className="font-mono text-sm leading-6">{horse.microchipNo}</dd>
                <dt className="text-muted-foreground">Hộ chiếu</dt>
                <dd>{horse.passportNo ?? "Chưa có"}</dd>
              </dl>
              <div className="mt-2 flex flex-wrap gap-x-6">
                <button type="button" onClick={() => setEditing(horse)} aria-label={`Sửa hồ sơ ${horse.name}`} className={LINK}>
                  Sửa hồ sơ
                </button>
                {deletable(horse) && (
                  <button type="button" onClick={() => setDeleting(horse)} aria-label={`Xóa hồ sơ ${horse.name}`} className={BUTTON_DANGER}>
                    Xóa
                  </button>
                )}
              </div>
            </div>
          </li>
        ))}
      </ul>

      {editing && (
        <HorseDialog
          horse={editing === "new" ? null : editing}
          onClose={() => setEditing(null)}
          onDone={() => {
            setEditing(null);
            reload();
          }}
        />
      )}
      {deleting && (
        <ConfirmDialog
          open
          title={`Xóa hồ sơ ${deleting.name}?`}
          description="Hồ sơ bị xóa hẳn và không khôi phục được."
          confirmLabel="Xóa hồ sơ"
          loading={busy}
          onClose={() => setDeleting(null)}
          onConfirm={() => remove(deleting)}
        />
      )}
    </div>
  );
}
