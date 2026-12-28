"use client";

import Link from "next/link";
import { RouteMap } from "@/components/maps/route-map";
import { FileLink } from "@/components/ui/file-link";
import { HorseHealthLog } from "@/components/ui/horse-health-log";
import { PillTabs } from "@/components/ui/pill-tabs";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { useCountryFlag } from "@/hooks/use-country-flag";
import type { SpecialistJourneyProps } from "@/interfaces/specialist";
import * as ui from "@/lib/figma-classes";
import { formatDateTime, INCIDENT_STATUS_META, INCIDENT_TYPE_LABELS, SEVERITY_META, TRIP_LOG_LABELS, TRIP_STATUS_META } from "@/lib/format";
import { STOP_STATUS_META, STOP_TYPE_LABELS } from "@/lib/trip-rules";
import { cn } from "@/lib/utils";

/** Hành trình và sức khỏe ngựa cho Chuyên viên: chỉ xem. */
export function SpecialistJourney({ order, trips, trip, incidents, logs, leg, onLegChange, shown, map }: SpecialistJourneyProps) {
  const flag = useCountryFlag();
  const next = trip?.stops.find((stop) => stop.status === "PENDING");

  return (
    <div className={ui.PAGE}>
      <StaffHeader title={`Hành trình & Sức khỏe · ${order.orderCode}`} description={
          <>
            {order.customerName} · {flag(order.origin.countryId)}
            {order.origin.cityName} → {flag(order.destination.countryId)}
            {order.destination.cityName}
          </>
        }>
        <Link href={`/documents/${order.id}`} className={ui.HEADER_BUTTON}>
          ← Hồ sơ kiểm dịch
        </Link>
        <Link href={`/orders/${order.id}`} className={ui.HEADER_BUTTON_PRIMARY}>
          Xem chi tiết đơn
        </Link>
      </StaffHeader>

      {!trip && <p className="text-sm text-muted-foreground">Đơn này chưa được lập chuyến.</p>}
      {trip && (
        <div className="grid items-start gap-[18px] xl:grid-cols-[minmax(0,1fr)_404px]">
          <div className="space-y-[15px]">
            <section className={cn(ui.CARD, "space-y-3")}>
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h2 className="text-sm font-semibold">
                  Chặng {trip.sequenceNo} · {trip.vehicleCodeOrPlate}
                </h2>
                <StatusBadge dot label={TRIP_STATUS_META[trip.status].label} tone={TRIP_STATUS_META[trip.status].tone} />
              </div>
              {trips.length > 1 && (
                <PillTabs
                  value={leg}
                  onChange={onLegChange}
                  options={[{ value: "all", label: "Toàn tuyến" }, ...trips.map((t) => ({ value: String(t.sequenceNo), label: `Chặng ${t.sequenceNo}` }))]}
                />
              )}
              <RouteMap {...map} />
              <dl className="grid gap-3 text-xs sm:grid-cols-4">
                {[
                  trip.actualStart ? ["Khởi hành thực tế", formatDateTime(trip.actualStart)] : ["Khởi hành dự kiến", formatDateTime(trip.plannedStart)],
                  ["Điểm kế tiếp", next?.locationName ?? "—"],
                  ["Dự kiến đến", formatDateTime(next?.plannedArrival)],
                  ["Cập nhật vị trí", formatDateTime(trip.lastLocationAt)],
                ].map(([label, value]) => (
                  <div key={label}>
                    <dt className="text-muted-foreground">{label}</dt>
                    <dd className="font-semibold">{value}</dd>
                  </div>
                ))}
              </dl>
            </section>
            <section className={ui.CARD}>
              <h2 className="text-sm font-semibold">Tiến độ điểm dừng</h2>
              {shown.map((t) => (
                <ol key={t.tripId} className="text-xs">
                  {t.stops.map((stop) => {
                    const logs = t.statusLogs.filter((log) => log.stopId === stop.id);
                    const type = stop.stopType && ((stop.stopType === "OTHER" && stop.customTypeName) || STOP_TYPE_LABELS[stop.stopType]);
                    return (
                    <li key={stop.id} className="flex items-center justify-between gap-3 border-t border-border-subtle py-2.5">
                      <div>
                        <p className="font-semibold">
                          Chặng {t.sequenceNo} · {stop.sequenceNo}. {stop.locationName}
                          {type && <span className="font-normal text-muted-foreground"> · {type}</span>}
                        </p>
                        <p className="text-muted-foreground">
                          Dự kiến: {formatDateTime(stop.plannedArrival)}
                          {logs.length === 0 && stop.actualArrival && ` · Đã đến: ${formatDateTime(stop.actualArrival)}`}
                        </p>
                        {logs.map((log) => (
                          <p key={log.id}>
                            {[`${TRIP_LOG_LABELS[log.status]}: ${formatDateTime(log.reportedAt)}`, log.reportedByName, log.note].filter(Boolean).join(" · ")}
                            {log.photoUrl && (
                              <FileLink url={log.photoUrl} className="ml-2 font-medium text-[var(--status-info-fg)] underline">
                                {log.status === "CUSTOMS_CLEARED" ? "Xem biên bản" : "Xem ảnh"}
                              </FileLink>
                            )}
                          </p>
                        ))}
                      </div>
                      <StatusBadge dot {...STOP_STATUS_META[stop.status]} className="shrink-0 whitespace-nowrap" />
                    </li>
                    );
                  })}
                </ol>
              ))}
            </section>
          </div>

          <div className="space-y-[15px]">
            {incidents.map((incident) => (
              <section key={incident.id} className={cn(ui.CARD, "space-y-2 text-xs")}>
                <div className="flex flex-wrap gap-2">
                  <StatusBadge dot label={SEVERITY_META[incident.severity].label} tone={SEVERITY_META[incident.severity].tone} />
                  <StatusBadge dot label={INCIDENT_STATUS_META[incident.status].label} tone={INCIDENT_STATUS_META[incident.status].tone} />
                </div>
                <h2 className="text-[13px] font-semibold">{INCIDENT_TYPE_LABELS[incident.incidentType]}</h2>
                <p className="text-muted-foreground">{incident.description}</p>
                <p className="font-mono text-muted-foreground">{formatDateTime(incident.reportedAt)}</p>
              </section>
            ))}
            <HorseHealthLog logs={logs} />
          </div>
        </div>
      )}
    </div>
  );
}
