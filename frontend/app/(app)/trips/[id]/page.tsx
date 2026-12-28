"use client";

import { useState } from "react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { Plus } from "lucide-react";
import { AuthGuard } from "@/components/auth/auth-guard";
import { PlannerMap } from "@/components/maps/planner-map";
import { LegPanel } from "@/components/ui/leg-panel";
import { LoadState } from "@/components/ui/load-state";
import { ConfirmDialog } from "@/components/ui/modal";
import { PlaceSearch } from "@/components/ui/place-search";
import { ReasonDialog } from "@/components/ui/reason-dialog";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { StopDialog } from "@/components/ui/stop-dialog";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { formatDateTime, ORDER_STATUS_META } from "@/lib/format";
import { placeAt, type Place } from "@/lib/geoapify";
import { stopCoordinates } from "@/lib/geo-places";
import { canPlan, holdsResources, insertionIndex, isRoad, overlaps, tripBadge } from "@/lib/trip-rules";
import { cn } from "@/lib/utils";
import { managerService, orderService, tripService } from "@/services";
import { toast } from "@/stores/toast-store";
import type { StopInput, TripAssignment, TripStop } from "@/types/trip";

export default function TripPlanPage() {
  const { id } = useParams<{ id: string }>();
  const router = useRouter();
  const { data, error, reload } = useAsync(async () => {
    const current = await tripService.get(id);
    const [all, order, vehicles, drivers, escorts] = await Promise.all([
      tripService.list(),
      orderService.get(current.orderId),
      managerService.vehicles(),
      // Máy chủ chưa cho điều phối viên lấy danh sách nhân sự (BACKEND_GAPS.md).
      orderService.staff("DRIVER").catch(() => []),
      orderService.staff("ESCORT").catch(() => []),
    ]);
    // Các chặng của cùng một đơn, theo giờ đi.
    const legs = all
      .filter((t) => t.orderId === current.orderId && (t.status !== "CANCELLED" || t.id === id))
      .sort((a, b) => a.plannedStart.localeCompare(b.plannedStart));
    const clashes = all.filter((t) => t.id !== id && holdsResources(t.status) && overlaps(t, current));
    return { legs, clashes, order, vehicles, staff: { DRIVER: drivers, ESCORT: escorts } };
  }, id);
  const [busy, setBusy] = useState(false);
  // Tăng sau mỗi lần lưu lỗi để ô nhập trở về giá trị đã lưu.
  const [failures, setFailures] = useState(0);
  const [editing, setEditing] = useState<TripStop | null>(null);
  const [adding, setAdding] = useState<Partial<StopInput> | null>(null);
  const [deleting, setDeleting] = useState<TripStop | null>(null);
  const [removing, setRemoving] = useState<TripAssignment | null>(null);
  const [cancelling, setCancelling] = useState(false);
  const trip = data?.legs.find((leg) => leg.id === id);

  if (!data || !trip) return <LoadState error={error} onRetry={reload} />;
  const { legs, clashes, order, vehicles, staff } = data;
  const editable = trip.status === "PLANNED";

  async function run(action: () => Promise<unknown>, message: string) {
    setBusy(true);
    try {
      await action();
      toast.success(message);
      setEditing(null);
      setAdding(null);
      setDeleting(null);
      setRemoving(null);
      setCancelling(false);
    } catch (failure) {
      setFailures((count) => count + 1);
      toast.error("Không thực hiện được", failure instanceof Error ? failure.message : undefined);
    } finally {
      // Tải lại cả khi lỗi để ghim trở về đúng chỗ đã lưu.
      reload();
      setBusy(false);
    }
  }

  /** Điền sẵn điểm mới: chen vào đoạn đường gần nó nhất, giờ đến nằm giữa hai đầu đoạn. */
  function startStop(place: Place) {
    if (!trip) return;
    const { stops } = trip;
    const hasEnd = stops.at(-1)?.stopType === "DESTINATION";
    const lacksCustoms = order.transportType === "INTERNATIONAL" && !stops.some((stop) => stop.stopType === "CUSTOMS");
    let plannedArrival = !stops.length ? trip.plannedStart : trip.plannedEnd;
    if (stops.length > 1 && hasEnd) {
      const placed = stops.flatMap((stop) => {
        const at = stopCoordinates(stop);
        return at ? [{ stop, at }] : [];
      });
      const after = placed.length > 1 ? insertionIndex(placed.map((p) => p.at), [place.longitude, place.latitude]) : 0;
      const [from, to] = after ? [placed[after - 1].stop, placed[after].stop] : [stops[stops.length - 2], stops[stops.length - 1]];
      plannedArrival = new Date((Date.parse(from.plannedArrival) + Date.parse(to.plannedArrival)) / 2).toISOString();
    }
    setAdding({
      stopType: !stops.length ? "ORIGIN" : !hasEnd ? "DESTINATION" : lacksCustoms ? "CUSTOMS" : isRoad(trip.vehicle.vehicleType) ? "REST" : "TRANSIT",
      locationName: place.name,
      latitude: place.latitude,
      longitude: place.longitude,
      plannedArrival,
    });
  }

  async function pick(latitude: number, longitude: number) {
    const name = await placeAt(latitude, longitude).catch(() => null);
    startStop({ name: name ?? "", latitude, longitude });
  }

  function move(stopId: string, latitude: number, longitude: number) {
    const stop = trip?.stops.find((s) => s.id === stopId);
    if (!stop) return;
    const { stopType, customTypeName, locationName, cityId, plannedArrival, plannedDeparture } = stop;
    void run(
      () => tripService.saveStop(id, stopId, { stopType, customTypeName, locationName, cityId, plannedArrival, plannedDeparture, latitude, longitude }),
      "Đã chuyển điểm",
    );
  }

  async function addLeg() {
    setBusy(true);
    try {
      router.push(`/trips/${await tripService.createSuggested(order, vehicles, legs.filter((leg) => leg.status !== "CANCELLED").at(-1)?.plannedEnd)}`);
    } catch (failure) {
      toast.error("Không thêm được chặng", failure instanceof Error ? failure.message : undefined);
    } finally {
      setBusy(false);
    }
  }

  const mapLegs = legs.map((leg) => ({
    id: leg.id,
    byRoad: isRoad(leg.vehicle.vehicleType),
    stops: leg.stops.flatMap((stop) => {
      const at = stopCoordinates(stop);
      return at ? [{ id: stop.id, at, mark: String(stop.sequenceNo), label: stop.locationName }] : [];
    }),
  }));

  return (
    <AuthGuard allowedRoles={["FLEET_COORDINATOR"]}>
      <div className={ui.LIST_PAGE}>
        <StaffHeader
          title="Lập kế hoạch Lộ trình"
          description={`${order.orderCode} · ${order.customerName} · ${order.origin.cityName} → ${order.destination.cityName} · ${order.horseCount} ngựa`}
        >
          <StatusBadge dot {...ORDER_STATUS_META[order.status]} />
          <Link href="/trips" className={ui.HEADER_BUTTON}>
            ← Danh sách chuyến
          </Link>
        </StaffHeader>

        <div className="grid gap-3 lg:min-h-0 lg:flex-1 lg:grid-cols-[minmax(0,1fr)_380px]">
          <div className="relative h-[460px] lg:h-auto lg:min-h-0">
            <PlannerMap legs={mapLegs} activeId={id} editable={editable} onPick={pick} onMove={move} onSelectLeg={(leg) => router.push(`/trips/${leg}`)} />
            {editable && (
              <div className="absolute left-14 right-3 top-3 z-10 max-w-md">
                <PlaceSearch onPick={startStop} />
              </div>
            )}
          </div>

          <aside className="space-y-2.5 lg:min-h-0 lg:overflow-y-auto lg:pr-1.5 lg:[scrollbar-width:thin]">
            {legs.map((leg, index) => {
              const active = leg.id === id;
              return (
                <section key={leg.id} className={cn(ui.CARD, "space-y-3 !p-3.5", active && "border-primary")}>
                  <Link href={`/trips/${leg.id}`} aria-current={active ? "true" : undefined} className="block">
                    <span className="flex items-center justify-between gap-2">
                      <span className="text-sm font-semibold">
                        Chặng {index + 1} · <span className="font-mono">{leg.vehicle.codeOrPlate}</span>
                      </span>
                      <StatusBadge dot {...tripBadge(leg, false)} />
                    </span>
                    <span className="mt-1 block text-xs text-muted-foreground">
                      {formatDateTime(leg.plannedStart)} → {formatDateTime(leg.plannedEnd)}
                    </span>
                  </Link>
                  {active && (
                    <LegPanel
                      key={`${leg.id}|${leg.plannedStart}|${leg.plannedEnd}|${leg.flightNumber}|${failures}`}
                      trip={leg}
                      clashes={clashes}
                      order={order}
                      vehicles={vehicles}
                      staff={staff}
                      busy={busy}
                      run={run}
                      onEditStop={setEditing}
                      onDeleteStop={setDeleting}
                      onRemove={setRemoving}
                      onCancel={() => setCancelling(true)}
                    />
                  )}
                </section>
              );
            })}
            {canPlan(order.status) && <button
              type="button"
              disabled={busy}
              onClick={addLeg}
              className="flex h-11 w-full items-center justify-center gap-2 rounded-[15px] border border-dashed border-input text-sm font-medium hover:bg-uma-white/60"
            >
              <Plus className="h-4 w-4" aria-hidden="true" />
              Thêm chặng
            </button>}
          </aside>
        </div>

        {(editing || adding) && (
          <StopDialog
            stop={editing ?? undefined}
            initial={adding ?? undefined}
            used={trip.stops.map((stop) => stop.stopType)}
            busy={busy}
            onClose={() => {
              setEditing(null);
              setAdding(null);
            }}
            onSave={(input) => run(() => tripService.saveStop(id, editing?.id ?? null, input), "Đã lưu điểm dừng")}
          />
        )}
        <ConfirmDialog
          open={!!deleting}
          onClose={() => setDeleting(null)}
          title="Xóa điểm dừng"
          description={deleting?.locationName ?? ""}
          confirmLabel="Xóa điểm dừng"
          loading={busy}
          onConfirm={() => run(() => tripService.deleteStop(id, deleting!.id), "Đã xóa điểm dừng")}
        />
        <ConfirmDialog
          open={!!removing}
          onClose={() => setRemoving(null)}
          title="Gỡ phân công"
          description={`${removing?.fullName ?? ""} sẽ không còn trong chặng này.`}
          confirmLabel="Gỡ phân công"
          loading={busy}
          onConfirm={() => run(() => tripService.unassign(id, removing!.id), "Đã gỡ phân công")}
        />
        {cancelling && (
          <ReasonDialog
            title={`Hủy chặng của đơn ${trip.orderCode}`}
            label="Lý do"
            confirmLabel="Xác nhận hủy chặng"
            destructive
            busy={busy}
            onClose={() => setCancelling(false)}
            onConfirm={(reason) => run(() => tripService.cancel(id, reason), "Đã hủy chặng")}
          />
        )}
      </div>
    </AuthGuard>
  );
}
