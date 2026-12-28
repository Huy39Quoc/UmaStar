import { Fact } from "@/components/ui/fact";
import type { OrderPanelProps } from "@/interfaces/trip";
import * as ui from "@/lib/figma-classes";
import { formatDateTime } from "@/lib/format";
import { cn } from "@/lib/utils";

/** Thông tin đơn cạnh bản đồ lập chuyến. Chỉ xem. */
export function OrderPanel({ order, documents, horses }: OrderPanelProps) {
  return (
    <>
      <section className={cn(ui.CARD, "grid grid-cols-2 gap-3 !p-3.5")}>
        <Fact label="Khởi hành dự kiến" value={formatDateTime(order.requestedDeparture)} />
        <Fact label="Đến dự kiến" value={order.requestedArrival ? formatDateTime(order.requestedArrival) : "—"} />
        <Fact label="Loại tuyến" value={order.transportType === "DOMESTIC" ? "Nội địa" : "Quốc tế"} />
        {documents && <Fact label="Giấy tờ" value={documents.totalCount ? `${documents.approvedCount}/${documents.totalCount} đạt` : "Không yêu cầu"} hint={documents.rejectedCount ? `${documents.rejectedCount} bị trả` : null} />}
      </section>
      <section className={cn(ui.CARD, "space-y-1.5 !p-3.5 text-xs")}>
        <h2 className="text-sm font-semibold">Yêu cầu chung</h2>
        <p className="leading-[18px]">{order.specialRequirements ?? "Không có"}</p>
      </section>
      <section className={cn(ui.CARD, "space-y-3 !p-3.5 text-xs")}>
        <h2 className="text-sm font-semibold">Ngựa &amp; chăm sóc</h2>
        {order.horses.map((horse) => {
          const profile = horses.find((item) => item.id === horse.horseId);
          return (
            <article key={horse.horseId} className="space-y-1 border-t border-border-subtle pt-3">
              <p className="flex justify-between gap-2 font-semibold">
                {horse.horseName}
                {horse.stallNumber && <span className="font-mono">Khoang {horse.stallNumber}</span>}
              </p>
              <p className="text-muted-foreground">
                {[horse.microchipNo, profile?.breed, profile?.weightKg && `${profile.weightKg} kg`].filter(Boolean).join(" · ")}
              </p>
              {[horse.specialNote, horse.preTransportNote].filter(Boolean).map((note) => (
                <p key={note} className="leading-[18px]">{note}</p>
              ))}
            </article>
          );
        })}
      </section>
      <section className={cn(ui.CARD, "grid grid-cols-2 gap-3 !p-3.5")}>
        <Fact label="Điều phối viên" value={order.coordinator?.fullName ?? "Chưa phân công"} />
        <Fact label="Chuyên viên kiểm dịch" value={order.specialist?.fullName ?? "Chưa phân công"} />
      </section>
    </>
  );
}
