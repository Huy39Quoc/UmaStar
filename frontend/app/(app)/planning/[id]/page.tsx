"use client";

import { useState } from "react";
import Link from "next/link";
import { useParams, useRouter, useSearchParams } from "next/navigation";
import { Plus } from "lucide-react";
import { AuthGuard } from "@/components/auth/auth-guard";
import { PlannerMap } from "@/components/maps/planner-map";
import { Button } from "@/components/ui/button";
import { LegPanel } from "@/components/ui/leg-panel";
import { LoadState } from "@/components/ui/load-state";
import { OrderPanel } from "@/components/ui/order-panel";
import { PillTabs } from "@/components/ui/pill-tabs";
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
import { canPlan, holdsResources, insertionIndex, isRoad, isStarted, overlaps, tripBadge, tripHref } from "@/lib/trip-rules";
import { cn } from "@/lib/utils";
import { managerService, orderService, tripService } from "@/services";
import { toast } from "@/stores/toast-store";
import type { StopInput, TripAssignment, TripStop } from "@/types/trip";

/** Một màn cho cả đơn: bản đồ, các chặng và thông tin đơn. Chặng đang chọn nằm trên URL (`?leg=`). */
export default function PlanningOrderPage() {
  const { id: orderId } = useParams<{ id: string }>();
  const requested = useSearchParams().get("leg");
  const router = useRouter();
  const { data, error, reload } = useAsync(async () => {
    const [all, order, vehicles, drivers, escorts] = await Promise.all([
      tripService.list(),
      orderService.get(orderId),
      managerService.vehicles(),
      // Máy chủ chưa cho điều phối viên lấy danh sách nhân sự (BACKEND_GAPS.md).
      orderService.staff("DRIVER").catch(() => []),
      orderService.staff("ESCORT").catch(() => []),
    ]);
    // Chưa lập chặng nào thì bản đồ hiện hai đầu của đơn.
    const ends = all.some((t) => t.orderId === orderId && t.status !== "CANCELLED") ? [] : await tripService.orderEnds(order);
    return { all, ends, order, vehicles, staff: { DRIVER: drivers, ESCORT: escorts } };
  }, orderId);
  // Hồ sơ và thông tin ngựa: máy chủ chưa mở cho điều phối viên, thiếu thì ẩn.
  const extras = useAsync(async () => {
    const [documents, horses] = await Promise.all([managerService.documents(orderId).catch(() => null), managerService.horses().catch(() => [])]);
    return { documents, horses };
  }, orderId);
  const [tab, setTab] = useState<"route" | "order">("route");
  const [busy, setBusy] = useState(false);
  // Tăng sau mỗi lần lưu lỗi để ô nhập trở về giá trị đã lưu.
  const [failures, setFailures] = useState(0);
  const [editing, setEditing] = useState<TripStop | null>(null);
  const [adding, setAdding] = useState<Partial<StopInput> | null>(null);
  const [deleting, setDeleting] = useState<TripStop | null>(null);
  const [removing, setRemoving] = useState<TripAssignment | null>(null);
  const [cancelling, setCancelling] = useState(false);

  if (data?.order.id !== orderId) return <LoadState error={error} onRetry={reload} />;
  const { all, ends, order, vehicles, staff } = data;
  // Các chặng của đơn theo giờ đi; chặng đã hủy chỉ hiện khi mở đích danh.
  const legs = all
    .filter((t) => t.orderId === orderId && (t.status !== "CANCELLED" || t.id === requested))
    .sort((a, b) => a.plannedStart.localeCompare(b.plannedStart));
  const trip = legs.find((leg) => leg.id === requested) ?? legs.find((leg) => leg.status === "PLANNED") ?? legs[0];
  const id = trip?.id ?? "";
  const clashes = trip ? all.filter((t) => t.id !== id && holdsResources(t.status) && overlaps(t, trip)) : [];
  const editable = trip?.status === "PLANNED";
  const care = [order.specialRequirements, ...order.horses.map((horse) => horse.specialNote && `${horse.horseName}: ${horse.specialNote}`)].filter(Boolean).join(" · ");
  const documents = extras.data?.documents ?? null;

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

  /** Mở hộp thoại thêm điểm ở vị trí `index`: điền sẵn loại, giờ đến nằm giữa điểm trước và điểm sau. */
  function insertStop(index: number, place?: Place) {
    if (!trip) return;
    const { stops } = trip;
    const [from, to] = [stops[index - 1], stops[index]];
    const lacksCustoms = order.transportType === "INTERNATIONAL" && !stops.some((stop) => stop.stopType === "CUSTOMS");
    const middle = () => new Date((Date.parse(from.plannedDeparture ?? from.plannedArrival) + Date.parse(to.plannedArrival)) / 2).toISOString();
    setAdding({
      stopType: !from ? "ORIGIN" : !to ? "DESTINATION" : lacksCustoms ? "CUSTOMS" : isRoad(trip.vehicle.vehicleType) ? "REST" : "TRANSIT",
      locationName: place?.name,
      latitude: place?.latitude,
      longitude: place?.longitude,
      plannedArrival: !from ? trip.plannedStart : !to ? trip.plannedEnd : middle(),
    });
  }

  /** Điểm chọn từ bản đồ hoặc ô tìm kiếm: chen vào đoạn đường gần nó nhất. */
  function startStop(place: Place) {
    if (!trip) return;
    const { stops } = trip;
    const hasEnd = stops.at(-1)?.stopType === "DESTINATION";
    let index = hasEnd ? stops.length - 1 : stops.length;
    if (stops.length > 1 && hasEnd) {
      const placed = stops.flatMap((stop) => {
        const at = stopCoordinates(stop);
        return at ? [{ stop, at }] : [];
      });
      const after = placed.length > 1 ? insertionIndex(placed.map((p) => p.at), [place.longitude, place.latitude]) : 0;
      if (after) index = stops.indexOf(placed[after].stop);
    }
    insertStop(index, place);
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
      const created = await tripService.createSuggested(order, vehicles, legs.filter((leg) => leg.status !== "CANCELLED").at(-1)?.plannedEnd);
      router.replace(`/planning/${orderId}?leg=${created}`);
    } catch (failure) {
      toast.error("Không tạo được chặng", failure instanceof Error ? failure.message : undefined);
    } finally {
      reload();
      setBusy(false);
    }
  }

  function select(legId: string) {
    const leg = legs.find((item) => item.id === legId);
    if (leg && leg.id !== id) router.push(tripHref(leg));
  }

  const mapLegs = legs.map((leg) => ({
    id: leg.id,
    byRoad: isRoad(leg.vehicle.vehicleType),
    stops: leg.stops.flatMap((stop) => {
      const at = stopCoordinates(stop);
      return at ? [{ id: stop.id, at, mark: String(stop.sequenceNo), label: stop.locationName }] : [];
    }),
  }));
  if (!legs.length) mapLegs.push({ id, byRoad: false, stops: ends.map((end, index) => ({ id: end.label, at: end.at, mark: String(index + 1), label: end.label })) });

  return (
    <AuthGuard allowedRoles={["FLEET_COORDINATOR"]}>
      <div className={ui.LIST_PAGE}>
        <StaffHeader
          title="Lập kế hoạch Lộ trình"
          description={`${order.orderCode} · ${order.customerName} · ${order.origin.cityName} → ${order.destination.cityName} · ${order.horseCount} ngựa`}
        >
          <StatusBadge
            dot
            tone={ORDER_STATUS_META[order.status].tone}
            label={`${ORDER_STATUS_META[order.status].label}${documents?.totalCount ? ` · ${documents.approvedCount}/${documents.totalCount} giấy tờ` : ""}`}
          />
          <Link href="/planning" className={ui.HEADER_BUTTON}>
            ← Đơn chờ lập chuyến
          </Link>
        </StaffHeader>

        <div className="grid gap-3 lg:min-h-0 lg:flex-1 lg:grid-cols-[minmax(0,1fr)_380px]">
          <div className="relative h-[460px] lg:h-auto lg:min-h-0">
            <PlannerMap legs={mapLegs} activeId={id} editable={editable} onPick={pick} onMove={move} onSelectLeg={select} />
            {editable && (
              <div className="absolute left-14 right-3 top-3 z-10 max-w-md rounded-xl shadow-lg">
                <PlaceSearch label="Tìm địa điểm để thêm điểm dừng" onPick={startStop} />
              </div>
            )}
          </div>

          <aside className="flex flex-col gap-2.5 lg:min-h-0">
            <PillTabs
              value={tab}
              onChange={setTab}
              options={[
                { value: "route", label: "Lộ trình" },
                { value: "order", label: "Đơn hàng" },
              ]}
            />
            <div className="space-y-2.5 lg:min-h-0 lg:flex-1 lg:overflow-y-auto lg:pr-1.5 lg:[scrollbar-width:thin]">
              {tab === "order" && <OrderPanel order={order} documents={documents} horses={extras.data?.horses ?? []} />}
              {tab === "route" && (
                <>
                  {care && (
                    <button type="button" onClick={() => setTab("order")} title={care} className={cn(ui.CARD, "block w-full !px-3.5 !py-2.5 text-left text-xs")}>
                      <span className="line-clamp-2">
                        <span className="font-semibold">Chăm sóc:</span> {care}
                      </span>
                    </button>
                  )}
                  {legs.map((leg, index) => {
                    const active = leg.id === id;
                    const started = isStarted(leg.status);
                    return (
                      <section key={leg.id} className={cn(ui.CARD, "space-y-3 !p-3.5", active && "border-primary")}>
                        <Link href={tripHref(leg)} aria-current={active ? "true" : undefined} className="block">
                          <span className="flex items-center justify-between gap-2">
                            <span className="text-sm font-semibold">
                              Chặng {index + 1} · <span className="font-mono">{leg.vehicle.codeOrPlate}</span>
                            </span>
                            <StatusBadge dot {...tripBadge(leg, false)} />
                          </span>
                          <span className="mt-1 flex justify-between gap-2 text-xs text-muted-foreground">
                            {formatDateTime(leg.plannedStart)} → {formatDateTime(leg.plannedEnd)}
                            {started && <span className="font-medium text-foreground">Theo dõi →</span>}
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
                            onInsertStop={insertStop}
                            onEditStop={setEditing}
                            onDeleteStop={setDeleting}
                            onRemove={setRemoving}
                            onCancel={() => setCancelling(true)}
                          />
                        )}
                      </section>
                    );
                  })}
                  {!legs.length && !canPlan(order.status) && <p className={cn(ui.CARD, "text-xs text-muted-foreground")}>Đơn này chưa có chặng nào.</p>}
                  {!legs.length && canPlan(order.status) && (
                    <Button className="w-full" loading={busy} onClick={addLeg}>
                      Tạo chặng đầu tiên
                    </Button>
                  )}
                  {legs.length > 0 && canPlan(order.status) && (
                    <button
                      type="button"
                      disabled={busy}
                      onClick={addLeg}
                      className="flex h-11 w-full items-center justify-center gap-2 rounded-[15px] border border-dashed border-input text-sm font-medium hover:bg-uma-white/60"
                    >
                      <Plus className="h-4 w-4" aria-hidden="true" />
                      Thêm chặng
                    </button>
                  )}
                </>
              )}
            </div>
          </aside>
        </div>

        {trip && (editing || adding) && (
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
        {trip && cancelling && (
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
