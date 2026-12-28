"use client";

import { Fragment, useEffect, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { ConfirmHandoverDialog } from "@/components/customer/confirm-handover-dialog";
import { Folio } from "@/components/customer/folio";
import { HandoverNote } from "@/components/customer/handover-note";
import { HealthNotes } from "@/components/customer/health-notes";
import { HorsePortrait } from "@/components/customer/horse-portrait";
import { JourneyMap } from "@/components/customer/journey-map";
import { OrderHero } from "@/components/customer/order-hero";
import { TaskList } from "@/components/customer/task-list";
import { TripStops } from "@/components/customer/trip-stops";
import { LoadState } from "@/components/ui/load-state";
import { PhotoStrip } from "@/components/ui/photo-strip";
import { ReasonDialog } from "@/components/ui/reason-dialog";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import { BUTTON_DANGER, BUTTON_OUTLINE, LINK, SHEET } from "@/lib/customer-classes";
import { canCancel, canEdit, customerTasks, shortTime } from "@/lib/customer-rules";
import { formatDateTime, INCIDENT_STATUS_META, INCIDENT_TYPE_LABELS, SEVERITY_META } from "@/lib/format";
import { customerService } from "@/services";
import { toast } from "@/stores/toast-store";
import type { CustomerHandover } from "@/types/customer";

const REFRESH = 60_000;

/** Một đơn, một trang: tiến độ, hành trình, biên bản, giấy tờ và thông tin đặt chuyến. */
export default function CustomerOrderPage() {
  const { id } = useParams<{ id: string }>();
  const { data, error, reload } = useAsync(() => customerService.dossier(id), `dossier:${id}`);
  const [confirming, setConfirming] = useState<CustomerHandover | null>(null);
  const [cancelling, setCancelling] = useState(false);
  const [busy, setBusy] = useState(false);
  const dossier = data?.order.id === id ? data : undefined;
  const running = dossier?.order.status === "IN_TRANSIT";

  useEffect(() => {
    if (!running) return;
    const timer = window.setInterval(reload, REFRESH);
    return () => window.clearInterval(timer);
  }, [running, reload]);

  // Nội dung tải sau nên trình duyệt không tự nhảy tới phần ghi trên địa chỉ.
  const loadedId = dossier?.order.id;
  useEffect(() => {
    if (loadedId && window.location.hash) document.getElementById(decodeURIComponent(window.location.hash.slice(1)))?.scrollIntoView();
  }, [loadedId]);

  if (!dossier) {
    return (
      <div className={`${SHEET} mt-[72px] pt-10`}>
        <LoadState error={error} onRetry={reload} />
      </div>
    );
  }

  const { order, documents, trips, handovers, health } = dossier;
  // Biên bản có phần riêng ngay bên dưới nên ở đây chỉ nhắc giấy tờ.
  const tasks = order.status === "DELIVERED" ? [] : customerTasks([order], { [order.id]: documents });
  const incidents = trips.flatMap((trip) => trip.openIncidents ?? []);
  const people = [
    { label: "Chuyên viên giấy tờ", person: order.specialist },
    { label: "Điều phối viên", person: order.coordinator },
  ].filter((item) => item.person);

  // Biên bản còn chờ khách thì đứng đầu, xong rồi thì lùi xuống sau hành trình.
  const pending = handovers.some((handover) => !handover.confirmedByCustomer);
  const handoverNotes = handovers.length > 0 && (
      <Folio id="ban-giao" title="Biên bản bàn giao">
        <div className="divide-y divide-border">
          {handovers.map((handover) => (
            <HandoverNote key={handover.id} handover={handover} onConfirm={() => setConfirming(handover)} />
          ))}
        </div>
      </Folio>
    );

  async function cancel(reason: string) {
    setBusy(true);
    try {
      await customerService.cancelOrder(id, reason);
      toast.success("Đã hủy đơn");
      setCancelling(false);
      reload();
    } catch (cause) {
      toast.error("Chưa hủy được đơn", cause instanceof Error ? cause.message : undefined);
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <OrderHero dossier={dossier} />
      <div className={`${SHEET} py-4`}>
        {incidents.length > 0 && (
          <Folio title="Đang có sự cố">
            <ul className="space-y-4">
              {incidents.map((incident) => (
                <li key={incident.id} className="border-l-4 border-[var(--status-danger-fg)] pl-5">
                  <p className="flex flex-wrap items-center gap-x-3 gap-y-1 text-lg font-semibold">
                    {INCIDENT_TYPE_LABELS[incident.incidentType]}
                    <StatusBadge label={`Mức ${SEVERITY_META[incident.severity].label.toLowerCase()}`} tone={SEVERITY_META[incident.severity].tone} className="text-[13px]" />
                    <StatusBadge {...INCIDENT_STATUS_META[incident.status]} className="text-[13px]" />
                  </p>
                  <p className="mt-1 max-w-[65ch] text-base leading-relaxed">{incident.description}</p>
                  <p className="mt-1 text-sm text-muted-foreground">Báo lúc {shortTime(incident.reportedAt)}{incident.horseName && `, liên quan ${incident.horseName}`}</p>
                </li>
              ))}
            </ul>
          </Folio>
        )}
        {tasks.length > 0 && (
          <Folio title="Đang chờ bạn">
            <TaskList tasks={tasks} />
          </Folio>
        )}
        {pending && handoverNotes}
        {trips.length > 0 && (
          <Folio title="Hành trình">
            <div className="space-y-10">
              <JourneyMap trips={trips} domestic={order.transportType === "DOMESTIC"} />
              <TripStops trips={trips} />
            </div>
          </Folio>
        )}
        {!pending && handoverNotes}
        {health.length > 0 && (
          <Folio title="Sức khỏe trên đường">
            <HealthNotes logs={health} />
          </Folio>
        )}
        <Folio title={order.horses.length === 1 ? "Chú ngựa đi chuyến này" : "Các chú ngựa đi cùng"}>
          <ul className="divide-y divide-border">
            {order.horses.map((horse) => (
              <li key={horse.horseId} className="flex gap-5 py-6 first:pt-0 last:pb-0">
                <HorsePortrait name={horse.horseName} photo={horse.preTransportPhotoUrls[0]} className="w-24 shrink-0 self-start" />
                <div className="min-w-0 flex-1 text-base leading-relaxed">
                  <p className="text-lg font-semibold">{horse.horseName}</p>
                  <dl className="mt-1 grid gap-x-5 gap-y-1 sm:grid-cols-[auto_minmax(0,1fr)]">
                    {[
                      ["Microchip", horse.microchipNo],
                      ["Vị trí chuồng", horse.stallNumber ?? "Chưa xếp"],
                      ["Trước chuyến", horse.preTransportNote],
                      ["Chăm sóc riêng", horse.specialNote],
                    ].map(
                      ([label, value]) =>
                        value && (
                          <Fragment key={label}>
                            <dt className="text-[15px] text-muted-foreground">{label}</dt>
                            <dd className="mb-1 sm:mb-0">{value}</dd>
                          </Fragment>
                        ),
                    )}
                  </dl>
                  {horse.preTransportPhotoUrls.length > 0 && (
                    <div className="mt-3 max-w-md">
                      <PhotoStrip urls={horse.preTransportPhotoUrls} />
                    </div>
                  )}
                </div>
              </li>
            ))}
          </ul>
        </Folio>
        {documents.totalCount > 0 && (
          <Folio title="Giấy tờ">
            <p className="text-lg">
              <span className="font-semibold tabular-nums">
                {documents.approvedCount} trên {documents.totalCount}
              </span>{" "}
              giấy tờ đã đạt.
            </p>
            <Link href={`/my/documents#${order.id}`} className={`${LINK} mt-1`}>
              Xem từng giấy tờ
            </Link>
          </Folio>
        )}
        <Folio title="Thông tin đặt chuyến">
          <dl className="grid gap-x-8 gap-y-6 text-base leading-relaxed sm:grid-cols-2">
            {[
              { label: "Đón tại", value: [order.origin.address, order.origin.cityName, order.origin.countryName] },
              { label: "Giao tại", value: [order.destination.address, order.destination.cityName, order.destination.countryName] },
              ...people.map(({ label, person }) => ({ label, value: [person?.fullName, person?.email] })),
              { label: "Yêu cầu chăm sóc", value: [order.specialRequirements ?? "Không có"] },
              { label: "Loại chuyến", value: [order.transportType === "DOMESTIC" ? "Trong nước" : "Quốc tế"] },
              { label: "Gửi yêu cầu", value: [formatDateTime(order.createdAt)] },
              ...(order.approvedAt ? [{ label: "Được duyệt", value: [formatDateTime(order.approvedAt)] }] : []),
            ].map((item) => (
              <div key={item.label}>
                <dt className="text-sm text-muted-foreground">{item.label}</dt>
                <dd className="font-medium">{item.value.filter(Boolean).join(", ")}</dd>
              </div>
            ))}
          </dl>
          {canCancel(order.status) && (
            <div className="mt-8 flex flex-wrap items-center gap-6">
              {canEdit(order.status) && (
                <Link href={`/my/orders/${order.id}/edit`} className={BUTTON_OUTLINE}>
                  Sửa đơn
                </Link>
              )}
              <button type="button" onClick={() => setCancelling(true)} className={BUTTON_DANGER}>
                Hủy đơn
              </button>
            </div>
          )}
        </Folio>
      </div>

      {confirming && (
        <ConfirmHandoverDialog
          handover={confirming}
          onClose={() => setConfirming(null)}
          onDone={() => {
            setConfirming(null);
            reload();
          }}
        />
      )}
      {cancelling && <ReasonDialog title={`Hủy đơn ${order.orderCode}?`} label="Lý do hủy" confirmLabel="Hủy đơn" destructive busy={busy} onClose={() => setCancelling(false)} onConfirm={(reason) => void cancel(reason)} />}
    </>
  );
}
