"use client";

import { useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { AuthGuard } from "@/components/auth/auth-guard";
import { RouteMap } from "@/components/maps/route-map";
import { Fact } from "@/components/ui/fact";
import { LoadState } from "@/components/ui/load-state";
import { PillTabs } from "@/components/ui/pill-tabs";
import { HorseHealthLog } from "@/components/ui/horse-health-log";
import { SpecialistJourney } from "@/components/ui/specialist-journey";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { Timeline } from "@/components/ui/timeline";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { formatCurrency, formatDateTime, INCIDENT_STATUS_META, INCIDENT_TYPE_LABELS, SEVERITY_META, TRIP_LOG_LABELS, TRIP_STATUS_META } from "@/lib/format";
import { stopCoordinates } from "@/lib/geo-places";
import { STOP_STATUS_META, STOP_TYPE_LABELS } from "@/lib/trip-rules";
import { cn } from "@/lib/utils";
import { managerService, orderService, tripService } from "@/services";
import { useAuthStore } from "@/stores";
import type { TripTracking } from "@/types/manager";

export default function OrderTrackingPage() {
  const { id } = useParams<{ id: string }>();
  const specialist = useAuthStore((s) => s.user?.role === "TRANSPORT_SPECIALIST");
  const { data, error, reload } = useAsync(async () => {
    // Chuyến đã hủy không thuộc hành trình của đơn.
    const activeTrips = async () => (await managerService.tracking(id)).filter((t) => t.status !== "CANCELLED");
    const healthLogs = async (list: TripTracking[]) =>
      (await Promise.all(list.map((t) => tripService.horseConditions(t.tripId)))).flat().sort((a, b) => b.recordedAt.localeCompare(a.recordedAt));
    // Chuyên viên không gọi được API sự cố, đổi tuyến và phương tiện.
    if (specialist) {
      const [order, trips] = await Promise.all([orderService.get(id), activeTrips()]);
      const [open, logs] = await Promise.all([managerService.openIncidents(id, trips), healthLogs(trips)]);
      return {
        order,
        trips,
        vehicles: [],
        extraCost: 0,
        open,
        logs,
      };
    }
    const [order, trips, incidents, changes, vehicles] = await Promise.all([
      orderService.get(id),
      activeTrips(),
      managerService.incidents(),
      managerService.routeChanges(),
      managerService.vehicles(),
    ]);
    return {
      order,
      trips,
      vehicles,
      // Mỗi chuyến có thể có một đề xuất chờ duyệt.
      extraCost: changes.filter((c) => c.orderId === id && c.status === "PENDING").reduce((sum, c) => sum + (c.extraCost ?? 0), 0),
      open: incidents.filter((i) => i.orderId === id && i.status !== "RESOLVED"),
      logs: await healthLogs(trips),
    };
  }, `${id}:${specialist}`);
  const [leg, setLeg] = useState("all");
  const loaded = data?.order.id === id ? data : undefined;

  if (!loaded) return <LoadState error={error} onRetry={reload} />;
  const { order, trips, vehicles, open, extraCost, logs } = loaded;
  const trip = trips.find((t) => t.status === "DEPARTED" || t.status === "IN_TRANSIT") ?? trips[trips.length - 1];
  const gps = trip?.currentLat != null && trip.currentLng != null ? ([trip.currentLng, trip.currentLat] as const) : null;
  const byRoad = (item: (typeof trips)[number]) => (specialist && order.transportType === "DOMESTIC") || vehicles.find((v) => v.codeOrPlate === item.vehicleCodeOrPlate)?.vehicleType === "HORSE_TRUCK";
  const vehicleName = (item: (typeof trips)[number]) => `${byRoad(item) ? "Xe tải" : "Máy bay"} ${item.vehicleCodeOrPlate}`;
  const shown = trips.filter((t) => leg === "all" || String(t.sequenceNo) === leg);
  // Cuối chuyến này là đầu chuyến kế tiếp nên chỉ đánh số mỗi nơi một lần.
  const points = shown
    .flatMap((t) => t.stops)
    .filter((stop) => stop.status !== "SKIPPED")
    .filter((stop, index, all) => stop.locationName !== all[index - 1]?.locationName)
    .flatMap((stop, index) => {
      const at = stopCoordinates(stop);
      const detail = stop.actualArrival ? `Đã đến ${formatDateTime(stop.actualArrival)}` : `Dự kiến ${formatDateTime(stop.plannedArrival)}`;
      return at ? [{ at, label: stop.locationName, mark: String(index + 1), detail }] : [];
    });
  const legs = shown.map((t) => ({ stops: t.stops.filter((stop) => stop.status !== "SKIPPED").map(stopCoordinates).filter((at) => at !== undefined), byRoad: byRoad(t) }));
  const travelled = shown.map((t) => t.path.map((p) => [p.longitude, p.latitude] as const)).filter((path) => path.length > 1);
  const milestones = shown
    .flatMap((t) => t.statusLogs)
    .sort((a, b) => b.reportedAt.localeCompare(a.reportedAt))
    .map((log) => ({
      title: [TRIP_LOG_LABELS[log.status], log.stopLocationName].filter(Boolean).join(" · "),
      time: formatDateTime(log.reportedAt),
      by: log.manual ? `${log.reportedByName} (Điều phối nhập thay)` : log.reportedByName,
      note: log.note,
      photoUrl: log.photoUrl,
    }));
  const markers =
    gps && shown.includes(trip) ? [{ at: gps, label: "Vị trí hiện tại", mark: "•" }] : [];
  if (specialist) {
    return (
      <AuthGuard allowedRoles={["TRANSPORT_SPECIALIST"]}>
        <SpecialistJourney
          order={order}
          trips={trips}
          trip={trip}
          incidents={open}
          logs={logs}
          leg={leg}
          onLegChange={setLeg}
          shown={shown}
          map={{ points, legs, travelled, markers }}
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
        : `${formatCurrency(order.quotedPrice, order.currency ?? "USD")}${extraCost ? ` (Phát sinh chờ duyệt: +${formatCurrency(extraCost, order.currency ?? "USD")})` : ""}`,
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
                <RouteMap points={points} legs={legs} travelled={travelled} markers={markers} />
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
                    <div className="grid gap-3 pb-3 pt-1 sm:grid-cols-2">
                      <Fact label="Khởi hành" value={t.actualStart ? formatDateTime(t.actualStart) : "Chưa khởi hành"} hint={`Kế hoạch ${formatDateTime(t.plannedStart)}`} />
                      <Fact label="Kết thúc" value={t.actualEnd ? formatDateTime(t.actualEnd) : "Chưa kết thúc"} hint={`Kế hoạch ${formatDateTime(t.plannedEnd)}`} />
                    </div>
                    <ol className="text-xs">
                      {t.stops.map((stop) => (
                        <li key={stop.id} className="flex flex-wrap items-center justify-between gap-2 border-t border-border-subtle py-2.5">
                          <div>
                            <p className="font-semibold">
                              {stop.sequenceNo}. {stop.locationName}
                            </p>
                            <p className="text-muted-foreground">
                              {[
                                stop.stopType && (stop.stopType === "OTHER" && stop.customTypeName ? stop.customTypeName : STOP_TYPE_LABELS[stop.stopType]),
                                stop.actualArrival ? `Đã đến: ${formatDateTime(stop.actualArrival)}` : `Dự kiến: ${formatDateTime(stop.plannedArrival)}`,
                                stop.actualDeparture ? `Đã rời: ${formatDateTime(stop.actualDeparture)}` : stop.plannedDeparture && `Rời dự kiến: ${formatDateTime(stop.plannedDeparture)}`,
                              ]
                                .filter(Boolean)
                                .join(" · ")}
                            </p>
                          </div>
                          <StatusBadge dot {...STOP_STATUS_META[stop.status]} />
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
              {open.length > 0 && (
                <section className={cn(ui.CARD, "space-y-2.5 text-xs")}>
                  <h2 className="text-[13px] font-semibold">Sự cố đang cần xử lý ({open.length})</h2>
                  {open.map((incident) => (
                    <Link key={incident.id} href={`/incidents/${incident.id}`} className="block space-y-1.5 border-t border-border-subtle pt-2.5">
                      <span className="flex flex-wrap items-center gap-2">
                        <span className="font-semibold">{INCIDENT_TYPE_LABELS[incident.incidentType]}</span>
                        <StatusBadge {...SEVERITY_META[incident.severity]} />
                        <StatusBadge dot {...INCIDENT_STATUS_META[incident.status]} />
                      </span>
                      <span className="block text-muted-foreground">{incident.description}</span>
                      <span className="block font-medium">Mở xử lý →</span>
                    </Link>
                  ))}
                </section>
              )}
              <HorseHealthLog logs={logs} />
              <section className={cn(ui.CARD, "space-y-2.5")}>
                <h2 className="text-[13px] font-semibold">Nhật ký hành trình ({milestones.length})</h2>
                {milestones.length === 0 ? <p className="text-xs text-muted-foreground">Chưa có mốc nào.</p> : <Timeline items={milestones} />}
              </section>
            </div>
          </div>
        )}
      </div>
    </AuthGuard>
  );
}
