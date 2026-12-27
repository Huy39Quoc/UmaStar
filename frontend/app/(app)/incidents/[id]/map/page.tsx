"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { AuthGuard } from "@/components/auth/auth-guard";
import { RouteMap } from "@/components/maps/route-map";
import { LoadState } from "@/components/ui/load-state";
import { StaffHeader } from "@/components/ui/staff-header";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { formatCurrency, formatDateTime } from "@/lib/format";
import { coordinatesOf, stopCoordinates } from "@/lib/geo-places";
import { managerService, orderService } from "@/services";

export default function RouteComparePage() {
  const { id } = useParams<{ id: string }>();
  const { data, error, reload } = useAsync(async () => {
    const incident = await managerService.incident(id);
    const [order, changes, trips, vehicles] = await Promise.all([
      orderService.get(incident.orderId),
      managerService.routeChanges(id),
      managerService.tracking(incident.orderId),
      managerService.vehicles(),
    ]);
    const trip = trips.find((t) => t.sequenceNo === incident.tripSequenceNo) ?? trips[trips.length - 1];
    const byRoad = vehicles.find((v) => v.codeOrPlate === trip?.vehicleCodeOrPlate)?.vehicleType === "HORSE_TRUCK";
    return { incident, order, change: changes[0], stops: trip?.stops ?? [], byRoad };
  }, id);
  const loaded = data?.incident.id === id ? data : undefined;

  if (!loaded) return <LoadState error={error} onRetry={reload} />;
  const { incident, order, change, stops, byRoad } = loaded;
  const markers =
    incident.latitude === null || incident.longitude === null
      ? []
      : [{ at: [incident.longitude, incident.latitude] as const, label: "Vị trí sự cố", mark: "!" }];
  // Số trên điểm khớp với thẻ điểm dừng bên dưới. Đề xuất chỉ có chữ mô tả nên phải tra tọa độ theo tên.
  const route = stops.flatMap((stop) => {
    const at = stopCoordinates(stop);
    return at ? [{ at, label: stop.locationName, mark: String(stop.sequenceNo) }] : [];
  });
  const via = coordinatesOf(change?.newRouteSummary ?? "");
  const points =
    via && route.length > 1
      ? [...route.slice(0, -1), { at: via, label: change!.newRouteSummary, mark: "+", highlight: true }, route[route.length - 1]]
      : route;
  const original = points === route ? undefined : route.map((point) => point.at);

  return (
    <AuthGuard allowedRoles={["LOGISTICS_MANAGER", "FLEET_COORDINATOR"]}>
      <div className={ui.PAGE}>
        <StaffHeader
          title="Bản đồ so sánh lộ trình"
          description={
            change
              ? `${order.orderCode} · Đề xuất: ${change.newRouteSummary}${change.extraCost ? `: thêm ${formatCurrency(change.extraCost, order.currency ?? "USD")}` : ""}`
              : `${order.orderCode} · Chưa có đề xuất đổi lộ trình`
          }
        >
          <Link href={`/incidents/${id}`} className={ui.HEADER_BUTTON}>
            ‹ Quay lại
          </Link>
        </StaffHeader>

        <RouteMap points={points} original={original} markers={markers} byRoad={byRoad} />
        <ul className="flex flex-wrap gap-4 text-xs text-muted-foreground">
          <li className="flex items-center gap-2">
            <span aria-hidden="true" className="w-6 border-t-[3px] border-primary" /> {original ? "Lộ trình đề xuất" : "Lộ trình"}
          </li>
          {original && (
            <li className="flex items-center gap-2">
              <span aria-hidden="true" className="w-6 border-t-2 border-dashed border-muted-foreground" /> Lộ trình gốc
            </li>
          )}
          {markers.length > 0 && (
            <li className="flex items-center gap-2">
              <span aria-hidden="true" className="h-2.5 w-2.5 rounded-full bg-destructive" /> Vị trí sự cố
            </li>
          )}
        </ul>

        <ol className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
          {stops.map((stop) => (
            <li key={stop.id} className="rounded-[10px] border bg-card px-3 py-2.5 text-xs">
              <p className="font-semibold">
                {stop.sequenceNo}. {stop.locationName}
              </p>
              <p className="text-muted-foreground">
                {stop.actualArrival ? `Đã đến ${formatDateTime(stop.actualArrival)}` : `Dự kiến ${formatDateTime(stop.plannedArrival)}`}
              </p>
            </li>
          ))}
        </ol>
      </div>
    </AuthGuard>
  );
}
