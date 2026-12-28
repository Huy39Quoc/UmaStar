"use client";

import { RouteMap } from "@/components/maps/route-map";
import type { JourneyMapProps } from "@/interfaces/customer";
import { isRoadLeg, shortTime } from "@/lib/customer-rules";
import { stopCoordinates } from "@/lib/geo-places";

export function JourneyMap({ trips, domestic }: JourneyMapProps) {
  const live = trips.map((trip) => ({ ...trip, stops: trip.stops.filter((stop) => stop.status !== "SKIPPED") }));
  const points = live
    .flatMap((trip) => trip.stops)
    // Cuối chặng này là đầu chặng sau nên chỉ ghim một lần.
    .filter((stop, index, all) => stop.locationName !== all[index - 1]?.locationName)
    .flatMap((stop, index) => {
      const at = stopCoordinates(stop);
      const detail = stop.actualArrival ? `Đã qua ${shortTime(stop.actualArrival)}` : `Dự kiến ${shortTime(stop.plannedArrival)}`;
      return at ? [{ at, label: stop.locationName, mark: String(index + 1), detail }] : [];
    });
  if (points.length < 2) return null;
  const legs = live.map((trip) => {
    const stops = trip.stops.map(stopCoordinates).filter((at) => at !== undefined);
    return { stops, byRoad: isRoadLeg(stops, domestic) };
  });
  const travelled = live.map((trip) => trip.path.map((p) => [p.longitude, p.latitude] as const)).filter((path) => path.length > 1);
  const moving = live.find((trip) => trip.currentLat !== null && trip.currentLng !== null && trip.status !== "DELIVERED");
  // Vị trí hiện tại trùng một điểm dừng thì điểm đó đã nói lên rồi.
  const here = moving && !points.some((p) => p.at[0] === moving.currentLng && p.at[1] === moving.currentLat) ? moving : undefined;

  return (
    <figure>
      <RouteMap
        points={points}
        legs={legs}
        travelled={travelled}
        markers={here ? [{ at: [here.currentLng!, here.currentLat!], label: "Vị trí báo gần nhất", mark: "" }] : []}
        className="h-[380px] rounded-2xl sm:h-[460px]"
      />
      {moving && <figcaption className="mt-3 text-sm text-muted-foreground">Vị trí cập nhật lúc {shortTime(moving.lastLocationAt)}. Đường bay vẽ minh họa.</figcaption>}
    </figure>
  );
}
