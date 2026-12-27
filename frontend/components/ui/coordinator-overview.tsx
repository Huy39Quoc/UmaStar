"use client";

import Link from "next/link";
import { LoadState } from "@/components/ui/load-state";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { formatCurrency, formatDate, ORDER_STATUS_META } from "@/lib/format";
import { isStarted, tripBadge } from "@/lib/trip-rules";
import { cn } from "@/lib/utils";
import { managerService, tripService } from "@/services";

const pad = (value: number) => String(value).padStart(2, "0");

/** Tổng quan của Điều phối viên (Figma 01). */
export function CoordinatorOverview() {
  const { data, error, reload } = useAsync(async () => {
    const [trips, orders, vehicles, incidents, changes] = await Promise.all([
      tripService.list(),
      tripService.plannableOrders(),
      managerService.vehicles(),
      managerService.incidents(),
      managerService.routeChanges(),
    ]);
    return { trips, orders, vehicles, incidents, changes };
  }, "coordinator-overview");

  if (!data) return <LoadState error={error} onRetry={reload} />;
  const { trips, orders, vehicles, incidents, changes } = data;
  const open = incidents.filter((i) => i.status !== "RESOLVED");
  const running = trips.filter((t) => isStarted(t.status) && t.status !== "DELIVERED");
  const waiting = orders.filter((o) => !trips.some((t) => t.orderId === o.id && t.status !== "CANCELLED" && t.confirmed));
  const ready = vehicles.filter((v) => v.status === "AVAILABLE").length;
  const change = changes.find((c) => c.status === "PENDING");
  const related = trips.find((t) => t.orderId === change?.orderId && isStarted(t.status));
  const stats = [
    ["Đơn chờ lập chuyến", pad(waiting.length), "/planning"],
    ["Chuyến đang chạy", pad(running.length), "/trips"],
    ["Phương tiện sẵn sàng", `${pad(ready)}/${pad(vehicles.length)}`, "/vehicles"],
    ["Sự cố cần xử lý", pad(open.length), "/incidents"],
  ];
  // Chuyến đang chạy đứng trước, rồi tới kế hoạch chưa xong.
  const focus = [...running, ...trips.filter((t) => t.status === "PLANNED")].slice(0, 3);

  return (
    <div className="space-y-5">
      <header className="min-h-[58px] lg:pr-[340px]">
        <h1 className="text-2xl font-semibold">Tổng quan Điều phối</h1>
        <p className="text-[13px] text-muted-foreground">Đơn chờ lập chuyến, tiến độ chuyến và tình huống cần xử lý.</p>
      </header>

      <div className="grid items-start gap-[18px] xl:grid-cols-[minmax(0,1fr)_360px]">
        <div className="space-y-[18px]">
          <section className={cn(ui.CARD, "grid gap-3 sm:grid-cols-4")}>
            {stats.map(([label, value, href]) => (
              <Link key={label} href={href}>
                <p className="text-xs text-muted-foreground">{label}</p>
                <p className="text-2xl font-semibold tabular-nums">{value}</p>
              </Link>
            ))}
          </section>

          <section className={cn(ui.CARD, "space-y-3 text-xs")}>
            <h2 className="text-[15px] font-semibold">Tiến độ các chuyến trọng tâm</h2>
            {!focus.length && <p className="text-muted-foreground">Chưa có chuyến nào.</p>}
            {focus.map((trip) => {
              const done = trip.stops.filter((s) => s.actualArrival).length;
              const incident = open.some((i) => i.orderId === trip.orderId && i.tripSequenceNo === trip.sequenceNo);
              return (
                <Link key={trip.id} href={`/trips/${trip.id}${isStarted(trip.status) ? "/tracking" : ""}`} className="block space-y-1.5">
                  <span className="flex flex-wrap items-center justify-between gap-2">
                    <span className="font-semibold">
                      {trip.orderCode} · Chuyến {trip.sequenceNo}
                    </span>
                    <StatusBadge dot {...tripBadge(trip, incident)} />
                  </span>
                  <span className="flex items-center gap-2">
                    <span className="h-1.5 flex-1 overflow-hidden rounded-full bg-[var(--chart-track)]" aria-hidden="true">
                      <span className="block h-full bg-[image:var(--chart-bar)]" style={{ width: `${(done / (trip.stops.length || 1)) * 100}%` }} />
                    </span>
                    <span className="font-mono text-muted-foreground">
                      {done}/{trip.stops.length} mốc
                    </span>
                  </span>
                </Link>
              );
            })}
          </section>

          <section className={cn(ui.CARD, "space-y-1 text-xs")}>
            <div className="flex items-center justify-between gap-2">
              <h2 className="text-[15px] font-semibold">Đơn chờ lập chuyến</h2>
              <Link href="/planning" className="font-medium">
                Xem tất cả →
              </Link>
            </div>
            {!waiting.length && <p className="text-muted-foreground">Không còn đơn nào chờ lập chuyến.</p>}
            {waiting.slice(0, 3).map((order) => (
              <Link
                key={order.id}
                href={`/planning/${order.id}`}
                className="flex flex-wrap items-center justify-between gap-2 border-t border-border-subtle py-2.5"
              >
                <span className="font-mono font-semibold">{order.orderCode}</span>
                <span className="min-w-0 flex-1">
                  {order.customerName} · {order.origin.cityName} → {order.destination.cityName}
                </span>
                <span className="font-mono text-muted-foreground">{formatDate(order.requestedDeparture)}</span>
                <StatusBadge dot {...ORDER_STATUS_META[order.status]} />
              </Link>
            ))}
          </section>
        </div>

        <div className="space-y-[18px]">
          <section className="space-y-3 rounded-[17px] bg-[image:var(--decision-surface)] p-[22px] text-xs text-uma-white shadow-lg">
            <p className="font-semibold text-uma-champagne">Đang chờ Manager duyệt</p>
            {change ? (
              <>
                <h2 className="text-xl font-semibold">{change.newRouteSummary}</h2>
                <p className="opacity-80">
                  {change.orderCode}
                  {change.extraCost ? ` · phụ phí +${formatCurrency(change.extraCost)}` : ""}
                </p>
                <p className="text-[13px]">{change.reason}</p>
                <Link
                  href={change.incidentId ? `/incidents/${change.incidentId}` : "/incidents"}
                  className="inline-flex min-h-[40px] items-center rounded-[10px] bg-accent px-6 text-sm font-semibold text-accent-foreground"
                >
                  Theo dõi đề xuất →
                </Link>
              </>
            ) : (
              <p className="text-[13px]">Không có đề xuất nào đang chờ.</p>
            )}
          </section>
          {related && (
            <Link href={`/trips/${related.id}/tracking`} className={cn(ui.CARD, "block text-xs")}>
              <p className="text-muted-foreground">Chuyến liên quan</p>
              <p className="mt-1 text-lg font-semibold">
                {related.orderCode} · Chuyến {related.sequenceNo}
              </p>
              <p className="text-muted-foreground">{related.vehicle.codeOrPlate}</p>
            </Link>
          )}
        </div>
      </div>
    </div>
  );
}
