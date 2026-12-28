"use client";

import Link from "next/link";
import { Fact } from "@/components/ui/fact";
import { PhotoStrip } from "@/components/ui/photo-strip";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { useCountryFlag } from "@/hooks/use-country-flag";
import type { SpecialistOrderProps } from "@/interfaces/specialist";
import * as ui from "@/lib/figma-classes";
import { formatCurrency, formatDateTime, ORDER_STATUS_META } from "@/lib/format";
import { cn } from "@/lib/utils";

const TRACKABLE = ["IN_TRANSIT", "DELIVERED", "COMPLETED"];

/** Chi tiết đơn cho Chuyên viên: chỉ xem, không có thao tác duyệt, hủy hay phân công. */
export function SpecialistOrder({ order }: SpecialistOrderProps) {
  const flag = useCountryFlag();
  const stops = [
    ["Điểm đón", order.origin, "Khởi hành dự kiến", order.requestedDeparture],
    ["Điểm đến", order.destination, "Đến dự kiến", order.requestedArrival],
  ] as const;

  return (
    <div className={ui.PAGE}>
      <StaffHeader title={`Chi tiết đơn ${order.orderCode}`} description={
          <>
            {order.customerName} · {flag(order.origin.countryId)}
            {order.origin.cityName} → {flag(order.destination.countryId)}
            {order.destination.cityName}
          </>
        }>
        <Link href={`/documents/${order.id}`} className={ui.HEADER_BUTTON}>
          ← Hồ sơ kiểm dịch
        </Link>
        {TRACKABLE.includes(order.status) && (
          <Link href={`/orders/${order.id}/journey`} className={ui.HEADER_BUTTON_PRIMARY}>
            Theo dõi hành trình
          </Link>
        )}
      </StaffHeader>

      <section className={cn(ui.CARD, "space-y-3")}>
        <div className="flex flex-wrap items-center gap-2.5">
          <h2 className="text-[15px] font-semibold">Tóm tắt đơn & phân công</h2>
          <StatusBadge dot {...ORDER_STATUS_META[order.status]} />
          <StatusBadge dot label={order.transportType === "DOMESTIC" ? "Nội địa" : "Quốc tế"} tone="info" />
        </div>
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <Fact label="Khách hàng" value={order.customerName} />
          <Fact label="Báo giá đã duyệt" value={order.quotedPrice == null ? "Chưa báo giá" : formatCurrency(order.quotedPrice, order.currency ?? "USD")} />
          <Fact label="Thời điểm duyệt" value={formatDateTime(order.approvedAt)} />
          <Fact label="Số lượng ngựa" value={`${order.horseCount} ngựa`} />
          <Fact label="Chuyên viên phụ trách" value={order.specialist?.fullName ?? "Chưa phân công"} />
          <Fact label="Điều phối viên" value={order.coordinator?.fullName ?? "Chưa phân công"} />
          <Fact label="Thời điểm phân công" value={formatDateTime(order.assignedAt)} />
          {order.rejectReason && <Fact label="Lý do từ chối" value={order.rejectReason} />}
          {order.cancelReason && <Fact label="Lý do hủy" value={order.cancelReason} />}
        </div>
      </section>

      <section className={cn(ui.CARD, "space-y-3")}>
        <h2 className="text-[15px] font-semibold">Tuyến đường & yêu cầu chăm sóc</h2>
        <div className="grid gap-4 sm:grid-cols-2">
          {stops.map(([label, place, timeLabel, time]) => (
            <Fact
              key={label}
              label={label}
              value={
                <>
                  {flag(place.countryId)}
                  {[place.cityName, place.countryName, place.address].filter(Boolean).join(" · ")}
                </>
              }
              hint={`${timeLabel}: ${formatDateTime(time)}`}
            />
          ))}
        </div>
        <Fact label="Yêu cầu đặc biệt" value={order.specialRequirements ?? "Không có"} />
      </section>

      <section className={cn(ui.CARD, "space-y-3")}>
        <h2 className="text-[15px] font-semibold">Ngựa và ảnh trước vận chuyển ({order.horses.length})</h2>
        {order.horses.map((horse) => (
          <article key={horse.horseId} className="space-y-2 border-t border-border-subtle pt-3 text-xs">
            <div className="flex flex-wrap items-center gap-2.5">
              <h3 className="text-[13px] font-semibold">{horse.horseName}</h3>
              <span className="font-mono text-muted-foreground">Mã chip {horse.microchipNo}</span>
              {horse.stallNumber && <StatusBadge dot label={`Chuồng ${horse.stallNumber}`} tone="inspection" />}
            </div>
            {horse.specialNote && <p>Ghi chú chăm sóc: {horse.specialNote}</p>}
            {horse.preTransportNote && <p className="text-muted-foreground">Tình trạng trước khi đi: {horse.preTransportNote}</p>}
            <PhotoStrip urls={horse.preTransportPhotoUrls} />
          </article>
        ))}
      </section>
    </div>
  );
}
