"use client";

import { useState } from "react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { AuthGuard } from "@/components/auth/auth-guard";
import { Fact } from "@/components/ui/fact";
import { FileLink } from "@/components/ui/file-link";
import { IncidentReportDialog } from "@/components/ui/incident-report-dialog";
import { LoadState } from "@/components/ui/load-state";
import { Modal } from "@/components/ui/modal";
import { PhotoStrip } from "@/components/ui/photo-strip";
import { ReasonDialog } from "@/components/ui/reason-dialog";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { StatusLogDialog } from "@/components/ui/status-log-dialog";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import {
  CHANGE_STATUS_META,
  formatCurrency,
  formatDateTime,
  formatRouteSummary,
  INCIDENT_STATUS_META,
  INCIDENT_TYPE_LABELS,
  SEVERITY_META,
  VEHICLE_TYPE_LABELS,
  CONDITION_STAGE_LABELS,
  HORSE_CONDITION_META,
} from "@/lib/format";
import { loggableStops, stopAdjustment, STOP_STATUS_META, STOP_TYPE_LABELS, tripBadge } from "@/lib/trip-rules";
import { cn } from "@/lib/utils";
import { managerService, orderService, tripService } from "@/services";
import { toast } from "@/stores/toast-store";
import type { IncidentInput } from "@/types/manager";
import type { StatusLogInput, StopStatus, Trip, TripStop } from "@/types/trip";

export default function TripTrackingPage() {
  const { id } = useParams<{ id: string }>();
  const { data, error, reload } = useAsync(async () => {
    const trip = await tripService.get(id);
    const [order, live, conditions, incidents, changes, handover] = await Promise.all([
      orderService.get(trip.orderId),
      tripService.tracking(id),
      tripService.horseConditions(id),
      managerService.incidents(),
      managerService.routeChanges(),
      // Chưa bàn giao thì máy chủ trả lỗi.
      trip.status === "DELIVERED" ? managerService.handover(id).catch(() => null) : null,
    ]);
    const incident = incidents.find((i) => i.orderId === trip.orderId && i.tripSequenceNo === trip.sequenceNo && i.status !== "RESOLVED");
    return { trip, order, live, conditions, incident, change: changes.find((c) => incident && c.incidentId === incident.id), handover };
  }, id);
  const [dialog, setDialog] = useState<"log" | "handover" | "health" | "incident" | null>(null);
  const [adjusting, setAdjusting] = useState<{ stop: TripStop; status: StopStatus } | null>(null);
  const router = useRouter();
  const [busy, setBusy] = useState(false);
  const loaded = data?.trip.id === id ? data : undefined;

  if (!loaded) return <LoadState error={error} onRetry={reload} />;
  const { trip, order, live, conditions, incident, change, handover } = loaded;
  const running = trip.status === "DEPARTED" || trip.status === "IN_TRANSIT";
  const options = loggableStops(live.stops);
  const loggable = running && options.ARRIVED_STOP.length + options.CUSTOMS_CLEARED.length > 0;
  const route = `${order.origin.cityName} → ${order.destination.cityName}`;
  // Nhật ký xếp mới nhất ở trên nên bản ghi đầu tiên của mỗi ngựa là tình trạng hiện tại.
  const latest = conditions.filter((item, index) => conditions.findIndex((other) => other.horseId === item.horseId) === index);
  const badge = tripBadge(trip, !!incident);

  async function save(input: StatusLogInput) {
    setBusy(true);
    try {
      await tripService.report(id, input);
      toast.success("Đã ghi mốc");
      setDialog(null);
      reload();
    } catch (failure) {
      toast.error("Không ghi được mốc", failure instanceof Error ? failure.message : undefined);
    } finally {
      setBusy(false);
    }
  }

  async function adjust(reason: string) {
    if (!adjusting) return;
    setBusy(true);
    try {
      await tripService.adjustStop(id, adjusting.stop.id, adjusting.status, reason);
      toast.success(adjusting.status === "SKIPPED" ? "Đã bỏ qua điểm dừng" : "Đã hoàn tác mốc");
      setAdjusting(null);
      reload();
    } catch (failure) {
      toast.error("Không thực hiện được", failure instanceof Error ? failure.message : undefined);
    } finally {
      setBusy(false);
    }
  }

  async function report(target: Trip, input: IncidentInput, horseName: string | null) {
    setBusy(true);
    try {
      const incidentId = await managerService.reportIncident(target, input, horseName);
      toast.success("Đã báo sự cố");
      router.push(`/incidents/${incidentId}`);
    } catch (failure) {
      toast.error("Không gửi được", failure instanceof Error ? failure.message : undefined);
      setBusy(false);
    }
  }

  return (
    <AuthGuard allowedRoles={["FLEET_COORDINATOR"]}>
      <div className={ui.PAGE}>
        <StaffHeader title="Theo dõi Tiến độ Chuyến đi" description={`${trip.orderCode} · Chuyến ${trip.sequenceNo} · ${order.customerName} · ${route}`}>
          <Link href={`/trips/${id}/map`} className={ui.HEADER_BUTTON}>
            Xem bản đồ
          </Link>
          {trip.status === "DELIVERED" && (
            <button type="button" className={ui.HEADER_BUTTON} onClick={() => setDialog("handover")}>
              Biên bản bàn giao
            </button>
          )}
          <button type="button" className={ui.HEADER_BUTTON} onClick={() => setDialog("health")}>
            Nhật ký sức khỏe
          </button>
          <Link href="/trips" className={ui.HEADER_BUTTON}>
            ← Danh sách chuyến
          </Link>
        </StaffHeader>

        <section className={cn(ui.CARD, "grid gap-4 sm:grid-cols-2 lg:grid-cols-4")}>
          <Fact
            label="Phương tiện"
            value={`${trip.vehicle.codeOrPlate} ${trip.flightNumber ?? ""}`}
            hint={[VEHICLE_TYPE_LABELS[trip.vehicle.vehicleType], trip.vehicle.carrierName].filter(Boolean).join(" · ")}
          />
          <Fact label="Hành trình" value={route} hint={`${order.horseCount} ngựa · ${order.customerName}`} />
          <Fact label="Khởi hành thực tế" value={formatDateTime(live.actualStart)} />
          <Fact
            label="Trạng thái chuyến"
            value={<StatusBadge dot {...badge} />}
            hint={incident ? INCIDENT_STATUS_META[incident.status].label : null}
          />
        </section>

        <div className="grid items-start gap-[18px] xl:grid-cols-[minmax(0,1fr)_360px]">
          <div className="space-y-[15px]">
            <section className={cn(ui.CARD, "space-y-3")}>
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h2 className="text-sm font-semibold">Lộ trình &amp; tiến độ thực tế</h2>
                {live.lastLocationAt && <p className="font-mono text-xs text-muted-foreground">Cập nhật {formatDateTime(live.lastLocationAt)}</p>}
              </div>
              <ol className="text-xs">
                {live.stops.map((stop, index) => {
                  const next = running ? stopAdjustment(live.stops, index) : null;
                  return (
                  <li key={stop.id} className="flex flex-wrap items-center justify-between gap-2 border-t border-border-subtle py-2.5">
                    <div>
                      <p className="font-semibold">
                        {stop.sequenceNo}. {stop.locationName}
                      </p>
                      <p className="text-muted-foreground">
                        {stop.customTypeName ?? STOP_TYPE_LABELS[stop.stopType]} ·{" "}
                        {stop.actualArrival ? `Thực tế ${formatDateTime(stop.actualArrival)}` : `Dự kiến ${formatDateTime(stop.plannedArrival)}`}
                      </p>
                    </div>
                    <span className="flex items-center gap-3">
                      {next && (
                        <button type="button" className="font-medium text-muted-foreground underline hover:text-foreground" onClick={() => setAdjusting({ stop, status: next })}>
                          {next === "SKIPPED" ? "Bỏ qua" : "Hoàn tác"}
                        </button>
                      )}
                      <StatusBadge dot {...STOP_STATUS_META[stop.status]} />
                    </span>
                  </li>
                  );
                })}
              </ol>
            </section>

            <div className="grid gap-[15px] md:grid-cols-2">
              <section className={cn(ui.CARD, "space-y-2 text-xs")}>
                <h2 className="text-sm font-semibold">Tổ hiện trường</h2>
                {!trip.assignments.length && <p className="text-muted-foreground">Chưa phân công</p>}
                {trip.assignments.map((person) => (
                  <div key={person.id} className="flex flex-wrap justify-between gap-2">
                    <span>
                      <span className="font-semibold">{person.fullName}</span> · {person.assignmentRole === "DRIVER" ? "Tài xế" : "Đi kèm"}
                    </span>
                    {person.phone && (
                      <a href={`tel:${person.phone}`} className="font-mono">
                        {person.phone}
                      </a>
                    )}
                  </div>
                ))}
              </section>
              <section className={cn(ui.CARD, "space-y-2 text-xs")}>
                <h2 className="text-sm font-semibold">Phúc lợi ngựa · {order.horseCount} ngựa</h2>
                {!latest.length && <p className="text-muted-foreground">Chưa có ghi nhận.</p>}
                {latest.map((item) => (
                  <div key={item.id} className="flex items-center justify-between gap-2 border-t border-border-subtle pt-2">
                    <div>
                      <p className="font-semibold">{item.horseName}</p>
                      <p className="text-muted-foreground">
                        {formatDateTime(item.recordedAt)} · {item.recordedByName}
                      </p>
                    </div>
                    <StatusBadge dot {...HORSE_CONDITION_META[item.condition]} />
                  </div>
                ))}
              </section>
            </div>
          </div>

          <div className="space-y-[15px]">
            {incident && (
              <section className="space-y-2 rounded-[15px] bg-[image:var(--decision-surface)] p-[18px] text-xs text-uma-white">
                <p className="font-semibold text-uma-champagne">Sự cố đang mở · {SEVERITY_META[incident.severity].label}</p>
                <h2 className="text-[15px] font-semibold">{INCIDENT_TYPE_LABELS[incident.incidentType]}</h2>
                <p>{incident.description}</p>
                <Link href={`/incidents/${incident.id}`} className="inline-block font-semibold text-uma-champagne underline">
                  Xử lý sự cố →
                </Link>
              </section>
            )}
            {change && (
              <section className={cn(ui.CARD, "space-y-2 text-xs")}>
                <div className="flex items-center justify-between gap-2">
                  <h2 className="text-[13px] font-semibold">Đề xuất đổi lộ trình</h2>
                  <StatusBadge dot {...CHANGE_STATUS_META[change.status]} />
                </div>
                <p className="font-semibold">{formatRouteSummary(change.newRouteSummary)}</p>
                <p className="text-muted-foreground">
                  {change.extraCost ? `Phụ phí +${formatCurrency(change.extraCost, order.currency ?? "USD")}` : "Không phụ phí"}
                  {change.newEta && ` · Đến mới ${formatDateTime(change.newEta)}`}
                </p>
                <Link href={`/incidents/${change.incidentId}`} className="inline-block font-medium underline">
                  Xem chi tiết →
                </Link>
              </section>
            )}
            {loggable && (
              <button type="button" className={cn(ui.ROW_BUTTON_PRIMARY, "w-full justify-center")} onClick={() => setDialog("log")}>
                Ghi mốc hỗ trợ
              </button>
            )}
            {running && (
              <button type="button" className={cn(ui.ROW_BUTTON, "w-full justify-center")} onClick={() => setDialog("incident")}>
                Báo sự cố
              </button>
            )}
          </div>
        </div>

        {dialog === "log" && (
          <StatusLogDialog stops={live.stops} actualStart={live.actualStart} busy={busy} onClose={() => setDialog(null)} onSave={save} />
        )}
        {adjusting && (
          <ReasonDialog
            title={`${adjusting.status === "SKIPPED" ? "Bỏ qua" : "Hoàn tác"} ${adjusting.stop.locationName}`}
            label="Lý do"
            confirmLabel={adjusting.status === "SKIPPED" ? "Bỏ qua điểm dừng" : "Hoàn tác mốc"}
            busy={busy}
            onClose={() => setAdjusting(null)}
            onConfirm={adjust}
          />
        )}
        {dialog === "incident" && <IncidentReportDialog trips={[trip]} busy={busy} onClose={() => setDialog(null)} onSave={report} />}
        <Modal open={dialog === "handover"} onClose={() => setDialog(null)} title="Biên bản bàn giao">
          {!handover && <p className="text-sm text-muted-foreground">Chuyến này chưa có biên bản bàn giao.</p>}
          {handover && (
            <div className="space-y-3">
              <Fact label="Người nhận" value={handover.receiverName} hint={handover.receiverPhone} />
              <Fact label="Địa điểm và thời gian" value={handover.handoverLocation} hint={formatDateTime(handover.handedOverAt)} />
              <Fact label="Tình trạng ngựa" value={handover.horseConditionOnArrival ?? "Không ghi nhận"} hint={`Người bàn giao: ${handover.handedOverByName}`} />
              <Fact
                label="Khách xác nhận"
                value={handover.confirmedByCustomer ? `Đã xác nhận${handover.rating ? `, ${handover.rating} trên 5 sao` : ""}` : "Chờ xác nhận"}
                hint={handover.feedback}
              />
              {[handover.photoUrl, handover.signatureUrl].map(
                (url, index) =>
                  url && (
                    <FileLink key={url} url={url} className="mr-4 text-sm font-medium underline">
                      {index ? "Xem chữ ký" : "Xem ảnh bàn giao"}
                    </FileLink>
                  ),
              )}
            </div>
          )}
        </Modal>
        <Modal open={dialog === "health"} onClose={() => setDialog(null)} title="Nhật ký sức khỏe ngựa">
          {!conditions.length && <p className="text-sm text-muted-foreground">Chưa có ghi nhận.</p>}
          <ul className="space-y-3 text-sm">
            {conditions.map((item) => (
              <li key={item.id} className="border-t border-border-subtle pt-2 first:border-0 first:pt-0">
                <p className="font-semibold">
                  {item.horseName}: {HORSE_CONDITION_META[item.condition].label}
                </p>
                <p>{item.note}</p>
                <p className="text-xs text-muted-foreground">
                  {CONDITION_STAGE_LABELS[item.stage]} · {formatDateTime(item.recordedAt)} · {item.recordedByName}
                </p>
                {item.photoUrls.length > 0 && <PhotoStrip urls={item.photoUrls} />}
              </li>
            ))}
          </ul>
        </Modal>
      </div>
    </AuthGuard>
  );
}
