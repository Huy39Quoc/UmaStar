"use client";

import { useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { AuthGuard } from "@/components/auth/auth-guard";
import { Button } from "@/components/ui/button";
import { Fact } from "@/components/ui/fact";
import { LoadState } from "@/components/ui/load-state";
import { PhotoStrip } from "@/components/ui/photo-strip";
import { ReasonDialog } from "@/components/ui/reason-dialog";
import { RouteChangeDialog } from "@/components/ui/route-change-dialog";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { Timeline } from "@/components/ui/timeline";
import { useAsync } from "@/hooks";
import { floatFollow } from "@/hooks/use-float-follow";
import * as ui from "@/lib/figma-classes";
import {
  CHANGE_STATUS_META,
  formatCurrency,
  formatDateTime,
  formatRouteSummary,
  INCIDENT_STATUS_META,
  INCIDENT_TYPE_LABELS,
  SEVERITY_META,
} from "@/lib/format";
import { cn } from "@/lib/utils";
import { managerService, orderService, tripService } from "@/services";
import { useAuthStore } from "@/stores";
import { toast } from "@/stores/toast-store";

const CARD = `${ui.CARD} space-y-[15px]`;

/** Chênh lệch giữa giờ đến mới và giờ đến trước đó, ví dụ "Trễ hơn 4 giờ 30 phút". */
function etaShift(from: string | null | undefined, to: string | null | undefined) {
  if (!from || !to) return null;
  const minutes = Math.round((Date.parse(to) - Date.parse(from)) / 60000);
  if (!minutes) return "Không đổi giờ đến";
  const total = Math.abs(minutes);
  const parts = [Math.floor(total / 60) && `${Math.floor(total / 60)} giờ`, total % 60 && `${total % 60} phút`];
  return `${minutes > 0 ? "Trễ hơn" : "Sớm hơn"} ${parts.filter(Boolean).join(" ")}`;
}

export default function IncidentDetailPage() {
  const { id } = useParams<{ id: string }>();
  const { data, error, reload } = useAsync(async () => {
    const [incident, changes] = await Promise.all([managerService.incident(id), managerService.routeChanges(id)]);
    const order = await orderService.get(incident.orderId);
    // Điều phối viên cần chuyến của sự cố để mở màn theo dõi và đề xuất đổi lộ trình.
    const trips = useAuthStore.getState().user?.role === "FLEET_COORDINATOR" ? await tripService.list() : [];
    const trip = trips.find((t) => t.orderId === incident.orderId && t.sequenceNo === incident.tripSequenceNo);
    // Mỗi chuyến chỉ có một đề xuất chờ duyệt, kể cả khi đề xuất đó thuộc sự cố khác.
    const [allChanges, incidents] = trip ? await Promise.all([managerService.routeChanges(), managerService.incidents()]) : [[], []];
    const sameTrip = incidents.filter((i) => i.orderId === incident.orderId && i.tripSequenceNo === incident.tripSequenceNo).map((i) => i.id);
    const awaiting = allChanges.some((c) => c.status === "PENDING" && !!c.incidentId && sameTrip.includes(c.incidentId));
    return { incident, changes, order, trip, awaiting };
  }, id);
  const [dialog, setDialog] = useState<"reject" | "resolve" | "propose" | null>(null);
  const coordinator = useAuthStore((s) => s.user?.role === "FLEET_COORDINATOR");
  const [busy, setBusy] = useState(false);
  const loaded = data?.incident.id === id ? data : undefined;

  async function run(action: () => Promise<void>, message: string) {
    setBusy(true);
    try {
      await action();
      toast.success(message);
      setDialog(null);
      reload();
    } catch (cause) {
      toast.error("Không thực hiện được", cause instanceof Error ? cause.message : undefined);
    } finally {
      setBusy(false);
    }
  }

  if (!loaded) return <LoadState error={error} onRetry={reload} />;

  const { incident, changes, order, trip, awaiting } = loaded;
  // Máy chủ trả mới nhất trước.
  const [change, ...previous] = changes;
  const pending = change?.status === "PENDING";
  const code = incident.id.slice(0, 8).toUpperCase();
  // Giờ đến lúc đề xuất nằm trong chuỗi lộ trình cũ; không có thì lấy giờ đến của đơn.
  const oldEta = change?.oldRouteSummary?.match(/\d{4}-\d{2}-\d{2}T[\d:.]+Z/)?.[0] ?? order.requestedArrival;
  const oldRoute = change?.oldRouteSummary?.replace(/\s*\(dự kiến kết thúc [^)]*\)/, "");
  const shift = etaShift(oldEta, change?.newEta);
  // Đề xuất được khi chuyến đang chạy, sự cố còn mở và không có đề xuất đang chờ.
  const proposable = incident.status !== "RESOLVED" && !pending && !awaiting && (trip?.status === "DEPARTED" || trip?.status === "IN_TRANSIT");
  const events = [
    { title: "Báo sự cố", time: formatDateTime(incident.reportedAt), by: incident.reportedByName },
    ...[...changes].reverse().flatMap((item) => [
      { title: "Đề xuất đổi lộ trình", time: formatDateTime(item.requestedAt), by: item.requestedByName, note: item.newRouteSummary },
      ...(item.status === "PENDING"
        ? []
        : [
            {
              title: item.status === "APPROVED" ? "Duyệt phương án" : "Từ chối phương án",
              time: formatDateTime(item.decidedAt),
              by: item.approvedByName,
              note: item.decisionNote,
            },
          ]),
    ]),
    ...(incident.status === "RESOLVED"
      ? [{ title: "Đóng sự cố", time: formatDateTime(incident.resolvedAt), by: incident.resolvedByName, note: incident.resolutionNote }]
      : []),
  ];

  return (
    <AuthGuard allowedRoles={["LOGISTICS_MANAGER", "FLEET_COORDINATOR"]}>
      <div className={ui.PAGE}>
        <StaffHeader
          title={`${INCIDENT_TYPE_LABELS[incident.incidentType]} · ${code}`}
          description={`${order.orderCode} · Chặng ${incident.tripSequenceNo} · ${order.customerName} · ${order.horseCount} ngựa`}
        >
          <Link href="/incidents" className={ui.HEADER_BUTTON}>
            ← Danh sách sự cố
          </Link>
          <Link
            href={coordinator ? (trip ? `/trips/${trip.id}/tracking` : `/planning/${order.id}`) : `/orders/${order.id}`}
            className={ui.HEADER_BUTTON}
          >
            {coordinator && trip ? "Xem chuyến" : "Xem đơn"}
          </Link>
          <Link href={`/incidents/${id}/map`} className={ui.HEADER_BUTTON}>
            Xem bản đồ
          </Link>
        </StaffHeader>

        <div className="grid items-start gap-[19px] xl:grid-cols-[minmax(0,1fr)_384px]">
          <div className="space-y-[15px]">
            <section className={CARD}>
              <div className="flex flex-wrap items-center gap-2.5">
                <h2 className="text-[15px] font-semibold">Sự cố</h2>
                <StatusBadge {...SEVERITY_META[incident.severity]} />
                <StatusBadge dot {...INCIDENT_STATUS_META[incident.status]} />
              </div>
              <p className="text-[15px] leading-6">{incident.description}</p>
              <div className="grid gap-x-[19px] gap-y-[15px] border-t border-border-subtle pt-[15px] sm:grid-cols-2">
                <Fact label="Người báo" value={incident.reportedByName} hint={formatDateTime(incident.reportedAt)} />
                <Fact label="Ngựa liên quan" value={incident.horseName ?? "Không chỉ định"} />
                <Fact label="Tuyến của đơn" value={`${order.origin.cityName} → ${order.destination.cityName}`} />
                <Fact
                  label="Vị trí sự cố"
                  value={
                    incident.latitude === null || incident.longitude === null
                      ? "Chưa có tọa độ"
                      : `${incident.latitude.toFixed(4)}, ${incident.longitude.toFixed(4)}`
                  }
                />
              </div>
              {incident.photoUrl && <PhotoStrip urls={[incident.photoUrl]} />}
            </section>

            {change && (
              <section className={CARD}>
                <div className="flex flex-wrap items-center gap-2.5">
                  <h2 className="text-[15px] font-semibold">Phương án đổi lộ trình</h2>
                  <StatusBadge dot {...CHANGE_STATUS_META[change.status]} />
                </div>
                <Fact label="Lý do đề xuất" value={change.reason} />
                <div className="grid gap-3 border-t border-border-subtle pt-[15px] sm:grid-cols-2">
                  <div className="space-y-3 rounded-[10px] border border-border-subtle p-3">
                    <p className="text-xs font-semibold text-muted-foreground">Trước khi đổi</p>
                    <Fact label="Lộ trình" value={formatRouteSummary(oldRoute ?? null)} />
                    <Fact label="Giờ đến dự kiến" value={formatDateTime(oldEta)} />
                  </div>
                  <div className="space-y-3 rounded-[10px] border border-uma-champagne bg-uma-white/60 p-3">
                    <p className="text-xs font-semibold">Đề xuất mới</p>
                    <Fact label="Lộ trình" value={change.newRouteSummary} />
                    <Fact label="Giờ đến dự kiến" value={formatDateTime(change.newEta)} hint={shift} />
                  </div>
                </div>
              </section>
            )}

            {previous.length > 0 && (
              <section className={CARD}>
                <h2 className="text-[15px] font-semibold">Đề xuất trước đó ({previous.length})</h2>
                {previous.map((item) => (
                  <article key={item.id} className="space-y-3 border-t border-border-subtle pt-[15px]">
                    <StatusBadge dot {...CHANGE_STATUS_META[item.status]} />
                    <div className="grid gap-3 sm:grid-cols-2">
                      <Fact label="Lộ trình" value={item.newRouteSummary} hint={item.reason} />
                      <Fact label="Giờ đến dự kiến" value={formatDateTime(item.newEta)} hint={`Phát sinh +${formatCurrency(item.extraCost, order.currency ?? "USD")}`} />
                    </div>
                    {item.decisionNote && <Fact label="Ghi chú quyết định" value={item.decisionNote} />}
                  </article>
                ))}
              </section>
            )}
          </div>

          <div ref={floatFollow} className="space-y-[15px] transition-transform duration-700 ease-[cubic-bezier(0.22,1,0.36,1)]">
            <section className={cn(CARD, "shadow-[0_18px_40px_-18px_rgba(16,24,40,0.35)]")}>
              <h2 className="text-[15px] font-semibold">
                {pending ? (coordinator ? "Chờ Manager duyệt" : "Chờ bạn duyệt") : incident.status === "RESOLVED" ? "Sự cố đã đóng" : "Xử lý sự cố"}
              </h2>
              {change && (
                <div className="grid grid-cols-2 gap-3">
                  <Fact label="Chi phí phát sinh" value={`+${formatCurrency(change.extraCost, order.currency ?? "USD")}`} />
                  <Fact label="Thay đổi giờ đến" value={shift ?? "—"} />
                </div>
              )}
              {pending && change && !coordinator && (
                <div className="flex gap-2.5">
                  <Button
                    className="flex-1"
                    loading={busy && !dialog}
                    onClick={() => void run(() => managerService.decideRouteChange(change.id, "approve", ""), "Đã duyệt phương án")}
                  >
                    Duyệt phương án
                  </Button>
                  <Button variant="destructive" disabled={busy} onClick={() => setDialog("reject")}>
                    Từ chối
                  </Button>
                </div>
              )}
              {coordinator && proposable && (
                <Button variant={incident.status === "OPEN" ? "outline" : "primary"} className="w-full" disabled={busy} onClick={() => setDialog("propose")}>
                  Đề xuất đổi lộ trình
                </Button>
              )}
              {incident.status === "OPEN" && (
                <Button
                  variant={pending ? "outline" : "primary"}
                  className="w-full"
                  disabled={busy}
                  onClick={() => void run(() => managerService.setIncidentStatus(id, "HANDLING", ""), "Đã tiếp nhận sự cố")}
                >
                  Tiếp nhận xử lý
                </Button>
              )}
              {incident.status === "HANDLING" && (
                <Button variant={pending || coordinator ? "outline" : "primary"} className="w-full" disabled={busy || (coordinator && pending)} onClick={() => setDialog("resolve")}>
                  Đóng sự cố
                </Button>
              )}
              {incident.status === "RESOLVED" && !pending && (
                <StatusBadge dot {...INCIDENT_STATUS_META.RESOLVED} />
              )}
            </section>

            <section className={CARD}>
              <h2 className="text-[15px] font-semibold">Diễn biến</h2>
              <Timeline items={events} />
            </section>
          </div>
        </div>

        {dialog === "reject" && change && (
          <ReasonDialog
            title="Từ chối phương án"
            label="Lý do"
            confirmLabel="Xác nhận từ chối"
            destructive
            busy={busy}
            onClose={() => setDialog(null)}
            onConfirm={(text) => void run(() => managerService.decideRouteChange(change.id, "reject", text), "Đã từ chối phương án")}
          />
        )}
        {dialog === "propose" && (
          <RouteChangeDialog
            currency={order.currency ?? "USD"}
            busy={busy}
            onClose={() => setDialog(null)}
            onSave={(input) => void run(() => managerService.proposeRouteChange(id, input), "Đã gửi đề xuất cho Manager")}
          />
        )}
        {dialog === "resolve" && (
          <ReasonDialog
            title={`Đóng sự cố ${code}`}
            label="Ghi chú xử lý"
            confirmLabel="Đóng sự cố"
            maxLength={2000}
            busy={busy}
            onClose={() => setDialog(null)}
            onConfirm={(text) => void run(() => managerService.setIncidentStatus(id, "RESOLVED", text), "Đã đóng sự cố")}
          />
        )}
      </div>
    </AuthGuard>
  );
}
