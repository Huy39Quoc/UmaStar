"use client";

import Link from "next/link";
import type { HorsePanelProps } from "@/interfaces/specialist";
import * as ui from "@/lib/figma-classes";
import { formatDate, HORSE_SEX_LABELS } from "@/lib/format";
import { cn } from "@/lib/utils";

/** Chi tiết con ngựa đang chọn, đặt cạnh bảng. Chỉ xem. */
export function HorsePanel({ horse, orders }: HorsePanelProps) {
  const facts = [
    ["Mã chip", horse.microchipNo],
    ["Số hộ chiếu", horse.passportNo],
    ["Ngày sinh", horse.birthDate && formatDate(horse.birthDate)],
    ["Giới tính · Cân nặng", [horse.sex && HORSE_SEX_LABELS[horse.sex], horse.weightKg && `${horse.weightKg} kg`].filter(Boolean).join(" · ")],
    ["Màu lông", horse.color],
  ] as const;

  return (
    <aside aria-label={`Chi tiết ${horse.name}`} className={cn(ui.CARD, "space-y-3 text-xs lg:min-h-0 lg:w-[340px] lg:shrink-0 lg:overflow-y-auto lg:[scrollbar-width:thin]")}>
      <div>
        <h2 className="text-lg font-semibold">{horse.name}</h2>
        <p className="text-muted-foreground">{[horse.breed, horse.ownerName].filter(Boolean).join(" · ")}</p>
      </div>
      <dl>
        {facts.map(([label, value]) => (
          <div key={label} className="flex justify-between gap-3 border-t border-border-subtle py-2">
            <dt className="text-muted-foreground">{label}</dt>
            <dd className="text-right font-mono font-semibold">{value || "—"}</dd>
          </div>
        ))}
      </dl>
      <div>
        <h3 className="font-semibold">Lưu ý sức khỏe & chăm sóc</h3>
        <p className="mt-1 leading-[18px] text-muted-foreground">{horse.healthNotes || "Không có"}</p>
      </div>
      {orders.map((order) => (
        <Link key={order.id} href={`/orders/${order.id}`} className={cn(ui.HEADER_BUTTON_PRIMARY, "w-full justify-center")}>
          Xem đơn liên quan ({order.orderCode}) →
        </Link>
      ))}
    </aside>
  );
}
