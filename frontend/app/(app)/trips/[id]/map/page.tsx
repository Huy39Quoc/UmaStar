"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { AuthGuard } from "@/components/auth/auth-guard";
import { RouteMap } from "@/components/maps/route-map";
import { LoadState } from "@/components/ui/load-state";
import { StaffHeader } from "@/components/ui/staff-header";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { formatDateTime } from "@/lib/format";
import { stopCoordinates } from "@/lib/geo-places";
import { isRoad, isStarted, STOP_STATUS_META } from "@/lib/trip-rules";
import { tripService } from "@/services";

export default function TripMapPage() {
  const { id } = useParams<{ id: string }>();
  const { data, error, reload } = useAsync(async () => {
    const [trip, live] = await Promise.all([tripService.get(id), tripService.tracking(id)]);
    return { trip, live };
  }, id);
  const loaded = data?.trip.id === id ? data : undefined;

  if (!loaded) return <LoadState error={error} onRetry={reload} />;
  const { trip, live } = loaded;
  const started = isStarted(trip.status);
  const detail = (stop: (typeof live.stops)[number]) =>
    stop.actualArrival
      ? `${STOP_STATUS_META[stop.status].label} ${formatDateTime(stop.actualArrival)}`
      : `Dự kiến ${formatDateTime(stop.plannedArrival)}`;
  const points = live.stops.flatMap((stop) => {
    const at = stopCoordinates(stop);
    return at ? [{ at, label: stop.locationName, mark: String(stop.sequenceNo), detail: detail(stop) }] : [];
  });
  const position =
    live.currentLat != null && live.currentLng != null
      ? [{ at: [live.currentLng, live.currentLat] as const, label: "Vị trí hiện tại", mark: "•" }]
      : [];

  return (
    <AuthGuard allowedRoles={["FLEET_COORDINATOR"]}>
      <div className={ui.LIST_PAGE}>
        <StaffHeader
          title={started ? "Bản đồ hành trình" : "Bản đồ lộ trình"}
          description={`${trip.orderCode} · Chuyến ${trip.sequenceNo} · ${trip.vehicle.codeOrPlate}`}
        >
          <Link href={`/trips/${id}${started ? "/tracking" : ""}`} className={ui.HEADER_BUTTON}>
            ‹ Quay lại
          </Link>
        </StaffHeader>
        <RouteMap className="lg:h-auto lg:min-h-[260px] lg:flex-1" points={points} markers={position} byRoad={isRoad(trip.vehicle.vehicleType)} />
        <ol className="grid gap-3 text-xs sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-5">
          {live.stops.map((stop) => (
            <li key={stop.id} className={ui.CARD}>
              <p className="font-semibold">
                {stop.sequenceNo}. {stop.locationName}
              </p>
              <p className="text-muted-foreground">{detail(stop)}</p>
            </li>
          ))}
        </ol>
      </div>
    </AuthGuard>
  );
}
