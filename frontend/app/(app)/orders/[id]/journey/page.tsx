"use client";

import { useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { AuthGuard } from "@/components/auth/auth-guard";
import { RouteMap } from "@/components/maps/route-map";
import { LoadState } from "@/components/ui/load-state";
import { PillTabs } from "@/components/ui/pill-tabs";
import { SpecialistJourney } from "@/components/ui/specialist-journey";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { formatCurrency, formatDateTime, TRIP_STATUS_META } from "@/lib/format";
import { stopCoordinates } from "@/lib/geo-places";
import { cn } from "@/lib/utils";
import { managerService, orderService, tripService } from "@/services";
import { useAuthStore } from "@/stores";

export default function OrderTrackingPage() {
  const { id } = useParams<{ id: string }>();
  const specialist = useAuthStore((s) => s.user?.role === "TRANSPORT_SPECIALIST");
  const { data, error, reload } = useAsync(async () => {
    // Chuyên viên không gọi được API sự cố, đổi tuyến và phương tiện.
    if (specialist) {
      const [order, trips] = await Promise.all([orderService.get(id), managerService.tracking(id)]);
      const [open, logs] = await Promise.all([managerService.openIncidents(id, trips), Promise.all(trips.map((t) => tripService.horseConditions(t.tripId)))]);
      return {
        order,
        trips,
        vehicles: [],
        incident: undefined,
        change: undefined,
        open,
        logs: logs.flat().sort((a, b) => b.recordedAt.localeCompare(a.recordedAt)),
      };
    }
    const [order, trips, incidents, changes, vehicles] = await Promise.all([
      orderService.get(id),
      managerService.tracking(id),
      managerService.incidents(),
      managerService.routeChanges(),
      managerService.vehicles(),
    ]);
    return {
      order,
      trips,
      vehicles,
      incident: incidents.find((i) => i.orderId === id && i.status !== "RESOLVED"),
      change: changes.find((c) => c.orderId === id && c.status === "PENDING"),
      open: [],
      logs: [],
    };
  }, `${id}:${specialist}`);
  const [leg, setLeg] = useState("all");
  const loaded = data?.order.id === id ? data : undefined;

  if (!loaded) return <LoadState error={error} onRetry={reload} />;
  const { order, trips, vehicles, incident, change } = loaded;
  const trip = trips.find((t) => t.status === "DEPARTED" || t.status === "IN_TRANSIT") ?? trips[trips.length - 1];
  const gps = trip?.currentLat != null && trip.currentLng != null ? ([trip.currentLng, trip.currentLat] as const) : null;
  const byRoad = (item: (typeof trips)[number]) => (specialist && order.transportType === "DOMESTIC") || vehicles.find((v) => v.codeOrPlate === item.vehicleCodeOrPlate)?.vehicleType === "HORSE_TRUCK";
  const vehicleName = (item: (typeof trips)[number]) => `${byRoad(item) ? "Xe tải" : "Máy bay"} ${item.vehicleCodeOrPlate}`;
  const shown = trips.filter((t) => leg === "all" || String(t.sequenceNo) === leg);
  // Cuối chuyến này là đầu chuyến kế tiếp nên chỉ đánh số mỗi nơi một lần.
  const points = shown
    .flatMap((t) => t.stops)
    .filter((stop, index, all) => stop.locationName !== all[index - 1]?.locationName)
    .flatMap((stop, index) => {
      const at = stopCoordinates(stop);
      const detail = stop.actualArrival ? `Đã đến ${formatDateTime(stop.actualArrival)}` : `Dự kiến ${formatDateTime(stop.plannedArrival)}`;
      return at ? [{ at, label: stop.locationName, mark: String(index + 1), detail }] : [];
    });
  const legs = shown.map((t) => ({ stops: t.stops.map(stopCoordinates).filter((at) => at !== undefined), byRoad: byRoad(t) }));
  const markers =
    gps && shown.includes(trip) ? [{ at: gps, label: "Vị trí hiện tại", mark: "•" }] : [];
  if (specialist) {
    return (
      <AuthGuard allowedRoles={["TRANSPORT_SPECIALIST"]}>
        <SpecialistJourney
          order={order}
          trips={trips}
          trip={trip}
          incidents={loaded.open}
          logs={loaded.logs}
          leg={leg}
          onLegChange={setLeg}
          shown={shown}
          map={{ points, legs, markers }}
        />
      </AuthGuard>
    );
  }
  const facts = [
    ["Khách hàng & Tuyến", `${order.customerName} · ${order.origin.cityName} → ${order.destination.cityName} · ${order.horseCount} ngựa`],
    [
      "Báo giá đã duyệt",
      order.quotedPrice == null
        ? "Chưa báo giá"
        : `${formatCurrency(order.quotedPrice, order.currency ?? "USD")}${change?.extraCost ? ` (Phát sinh chờ duyệt: +${formatCurrency(change.extraCost, order.currency ?? "USD")})` : ""}`,
    ],
    ["Chuyên viên Thủ tục", order.specialist?.fullName ?? "Chưa phân công"],
    ["Điều phối viên", order.coordinator?.fullName ?? "Chưa phân công"],
  ];

  return (
    <AuthGuard allowedRoles={["LOGISTICS_MANAGER"]}>
      <div className={ui.PAGE}>
        <StaffHeader
          title={`Theo dõi đơn ${order.orderCode}`}
          description="Giám sát vị trí GPS và tiến độ từng chặng của chuyến vận chuyển."
        >
          <Link href="/orders" className={ui.HEADER_BUTTON}>
            ← Danh sách đơn
          </Link>
          <Link href="/incidents" className={ui.HEADER_BUTTON_PRIMARY}>
            Sự cố &amp; Đổi tuyến →
          </Link>
        </StaffHeader>

        {!trip && <p className="text-sm text-muted-foreground">Đơn này chưa được lập chuyến.</p>}
        {trip && (
          <div className="grid items-start gap-[18px] xl:grid-cols-[minmax(0,1fr)_404px]">
            <div className="space-y-[15px]">
              <section className={cn(ui.CARD, "space-y-3")}>
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex flex-wrap items-center gap-2.5">
                    <h2 className="text-sm font-semibold">Vị trí trực tiếp · Chặng {trip.sequenceNo}</h2>
                    <StatusBadge dot label={TRIP_STATUS_META[trip.status].label} tone={TRIP_STATUS_META[trip.status].tone} />
                  </div>
                  <p className="font-mono text-xs text-muted-foreground">
                    {gps ? `${trip.currentLat}° N, ${trip.currentLng}° E` : "Chưa có vị trí"}
                  </p>
                </div>
                {trips.length > 1 && (
                  <PillTabs
                    value={leg}
                    onChange={setLeg}
                    options={[{ value: "all", label: "Toàn tuyến" }, ...trips.map((t) => ({ value: String(t.sequenceNo), label: `Chặng ${t.sequenceNo}` }))]}
                  />
                )}
                <RouteMap points={points} legs={legs} markers={markers} />
                <dl className="grid gap-3 text-xs sm:grid-cols-3">
                  <div>
                    <dt className="text-muted-foreground">Phương tiện</dt>
                    <dd className="font-semibold">{vehicleName(trip)}</dd>
                  </div>
                  <div>
                    <dt className="text-muted-foreground">Cập nhật cuối</dt>
                    <dd className="font-semibold">{formatDateTime(trip.lastLocationAt)}</dd>
                  </div>
                </dl>
              </section>
              <section className={ui.CARD}>
                <h2 className="text-sm font-semibold">Các chặng và điểm dừng</h2>
                {shown.map((t) => (
                  <div key={t.tripId}>
                    <div className="flex flex-wrap items-center justify-between gap-2 pb-1 pt-3">
                      <h3 className="text-[13px] font-semibold">
                        Chặng {t.sequenceNo} · {vehicleName(t)}
                      </h3>
                      <StatusBadge dot label={TRIP_STATUS_META[t.status].label} tone={TRIP_STATUS_META[t.status].tone} />
                    </div>
                    <ol className="text-xs">
                      {t.stops.map((stop) => (
                        <li key={stop.id} className="flex flex-wrap items-center justify-between gap-2 border-t border-border-subtle py-2.5">
                          <div>
                            <p className="font-semibold">
                              {stop.sequenceNo}. {stop.locationName}
                            </p>
                            <p className="text-muted-foreground">
                              {stop.actualArrival ? `Đã đến: ${formatDateTime(stop.actualArrival)}` : `Dự kiến: ${formatDateTime(stop.plannedArrival)}`}
                            </p>
                          </div>
                          <StatusBadge dot label={stop.actualArrival ? "Đã qua" : "Chưa tới"} tone={stop.actualArrival ? "success" : "neutral"} />
                        </li>
                      ))}
                    </ol>
                  </div>
                ))}
              </section>
            </div>

            <div className="space-y-[15px]">
              <section className={cn(ui.CARD, "space-y-2.5 text-xs")}>
                <div className="flex justify-between gap-2">
                  <h2 className="text-[13px] font-semibold">Thông tin đơn &amp; Phụ trách</h2>
                  <Link href={`/documents/${id}`} className="font-medium text-[var(--status-info-fg)]">
                    Hồ sơ kiểm dịch →
                  </Link>
                </div>
                <dl className="space-y-2">
                  {facts.map(([label, value]) => (
                    <div key={label}>
                      <dt className="text-muted-foreground">{label}</dt>
                      <dd className="font-semibold">{value}</dd>
                    </div>
                  ))}
                </dl>
              </section>
              {incident && (
                <section className={cn(ui.CARD, "space-y-2 text-xs")}>
                  <h2 className="text-[13px] font-semibold">Cảnh báo sự cố đang cần xử lý</h2>
                  <p className="text-muted-foreground">{incident.description}</p>
                  <Link href={`/incidents/${incident.id}`} className={cn(ui.ROW_BUTTON_PRIMARY, "w-full justify-center")}>
                    Mở xử lý Sự cố &amp; Đổi tuyến →
                  </Link>
                </section>
              )}
            </div>
          </div>
        )}
      </div>
    </AuthGuard>
  );
}
