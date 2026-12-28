"use client";

import { useState } from "react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { AuthGuard } from "@/components/auth/auth-guard";
import { Button } from "@/components/ui/button";
import { Fact } from "@/components/ui/fact";
import { LoadState } from "@/components/ui/load-state";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { formatDateTime, ORDER_STATUS_META } from "@/lib/format";
import { canPlan, isStarted, tripBadge } from "@/lib/trip-rules";
import { cn } from "@/lib/utils";
import { managerService, orderService, tripService } from "@/services";
import { toast } from "@/stores/toast-store";
import type { Trip } from "@/types/trip";

export default function PlanningOrderPage() {
  const { id } = useParams<{ id: string }>();
  const router = useRouter();
  const { data, error, reload } = useAsync(async () => {
    // Hồ sơ và thông tin ngựa: máy chủ chưa mở cho điều phối viên, thiếu thì ẩn.
    const [order, trips, vehicles, documents, horses] = await Promise.all([
      orderService.get(id),
      tripService.list(),
      managerService.vehicles(),
      managerService.documents(id).catch(() => null),
      managerService.horses().catch(() => []),
    ]);
    return { order, trips: trips.filter((t) => t.orderId === id), vehicles, documents, horses };
  }, id);
  const [busy, setBusy] = useState(false);
  const loaded = data?.order.id === id ? data : undefined;

  if (!loaded) return <LoadState error={error} onRetry={reload} />;
  const { order, trips, vehicles, documents, horses } = loaded;
  const trip = trips.find((t) => t.status !== "CANCELLED");
  const route = `${order.origin.cityName} → ${order.destination.cityName}`;

  const tripHref = (t: Trip) => `/trips/${t.id}${isStarted(t.status) ? "/tracking" : ""}`;

  async function create() {
    setBusy(true);
    try {
      router.push(`/trips/${await tripService.createSuggested(order, vehicles)}`);
    } catch (failure) {
      toast.error("Không lập được chuyến", failure instanceof Error ? failure.message : undefined);
      setBusy(false);
    }
  }

  return (
    <AuthGuard allowedRoles={["FLEET_COORDINATOR"]}>
      <div className={ui.PAGE}>
        <StaffHeader title="Chi tiết Đơn được giao" description={`${order.orderCode} · ${order.customerName} · ${route}`}>
          <Link href="/planning" className={ui.HEADER_BUTTON}>
            ← Đơn chờ lập chuyến
          </Link>
        </StaffHeader>

        <section className={cn(ui.CARD, "grid gap-4 sm:grid-cols-2 lg:grid-cols-4")}>
          <Fact label="Khách hàng" value={order.customerName} />
          <Fact label="Tuyến vận chuyển" value={route} hint={`${order.transportType === "DOMESTIC" ? "Nội địa" : "Quốc tế"} · ${order.horseCount} ngựa`} />
          <Fact
            label="Khởi hành dự kiến"
            value={formatDateTime(order.requestedDeparture)}
            hint={order.requestedArrival ? `Đến dự kiến ${formatDateTime(order.requestedArrival)}` : null}
          />
          <Fact
            label="Hồ sơ pháp lý"
            value={<StatusBadge dot {...ORDER_STATUS_META[order.status]} />}
            hint={documents ? `${documents.approvedCount}/${documents.totalCount} đạt · ${documents.rejectedCount} bị trả` : null}
          />
        </section>

        <div className="grid items-start gap-[18px] xl:grid-cols-[minmax(0,1fr)_360px]">
          <div className="space-y-[15px]">
            <section className={cn(ui.CARD, "space-y-3")}>
              <h2 className="text-sm font-semibold">Ngựa trong đơn &amp; Yêu cầu chăm sóc</h2>
              {order.horses.map((horse) => {
                const profile = horses.find((h) => h.id === horse.horseId);
                return (
                  <article key={horse.horseId} className="grid gap-2 border-t border-border-subtle pt-3 text-xs sm:grid-cols-[1.2fr_1fr_70px_1.6fr]">
                    <div>
                      <p className="font-semibold">{horse.horseName}</p>
                      <p className="text-muted-foreground">{[profile?.breed, profile?.weightKg && `${profile.weightKg} kg`].filter(Boolean).join(" · ")}</p>
                    </div>
                    <p className="font-mono">{horse.microchipNo}</p>
                    <p className="font-mono">{horse.stallNumber ?? "—"}</p>
                    <p>{horse.specialNote ?? horse.preTransportNote ?? "—"}</p>
                  </article>
                );
              })}
            </section>
            <section className={cn(ui.CARD, "space-y-2 text-xs")}>
              <h2 className="text-sm font-semibold">Yêu cầu chung</h2>
              <p>{order.specialRequirements ?? "Không có"}</p>
            </section>
          </div>

          <div className="space-y-[15px]">
            <section className={cn(ui.CARD, "space-y-3 text-xs")}>
              <div className="flex items-center justify-between gap-2">
                <h2 className="text-sm font-semibold">Kế hoạch chuyến</h2>
                <StatusBadge dot {...(trip ? tripBadge(trip, false) : { label: "Chưa lập", tone: "neutral" })} />
              </div>
              {trips.map((t) => (
                <Link key={t.id} href={tripHref(t)} className="block border-t border-border-subtle pt-2">
                  <span className="block font-mono font-semibold">
                    Chuyến {t.sequenceNo} · {t.vehicle.codeOrPlate} {t.flightNumber}
                  </span>
                  <span className="text-muted-foreground">{t.stops.length} điểm dừng · {isStarted(t.status) ? "Theo dõi" : "Mở kế hoạch"} →</span>
                </Link>
              ))}
              {(trip || canPlan(order.status)) && (
                <Button className="w-full" loading={busy} onClick={() => (trip ? router.push(tripHref(trip)) : void create())}>
                  {!trip ? "Lập kế hoạch chuyến" : isStarted(trip.status) ? "Theo dõi chuyến" : "Mở bản đồ kế hoạch"}
                </Button>
              )}
            </section>
            <section className={cn(ui.CARD, "space-y-1.5 text-xs")}>
              <h2 className="text-[13px] font-semibold">Phụ trách đơn</h2>
              <p>Điều phối viên: {order.coordinator?.fullName ?? "Chưa phân công"}</p>
              <p>Chuyên viên kiểm dịch: {order.specialist?.fullName ?? "Chưa phân công"}</p>
            </section>
          </div>
        </div>

      </div>
    </AuthGuard>
  );
}
