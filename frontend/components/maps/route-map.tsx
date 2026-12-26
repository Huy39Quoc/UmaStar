"use client";

import { useEffect, useRef } from "react";
import type { Map as LeafletMap, PolylineOptions } from "leaflet";
import "leaflet/dist/leaflet.css";
import "maplibre-gl/dist/maplibre-gl.css";
import type { RouteMapProps } from "@/interfaces/staff";
import { flightArc } from "@/lib/flight-arc";
import { fetchTruckRoute, GEOAPIFY_KEY } from "@/lib/geoapify";
import { cn } from "@/lib/utils";

// Chưa khai khóa Geoapify thì dùng nền OpenFreeMap và đường thẳng.
const MAP_STYLE = GEOAPIFY_KEY
  ? `https://maps.geoapify.com/v1/styles/osm-bright/style.json?apiKey=${GEOAPIFY_KEY}`
  : "https://tiles.openfreemap.org/styles/liberty";

/** Chuyển sang [vĩ độ, kinh độ] của Leaflet. */
const latLng = ([lng, lat]: readonly [number, number]): [number, number] => [lat, lng];

/** Tên địa điểm đến từ dữ liệu nên đưa vào bản đồ dạng chữ, không phải HTML. */
function text(value: string) {
  const element = document.createElement("span");
  element.textContent = value;
  return element;
}

/** Bản đồ lộ trình thật (phóng to, kéo được), nền Geoapify. */
export function RouteMap({ points, original, markers = [], byRoad, legs, className }: RouteMapProps) {
  const holder = useRef<HTMLDivElement>(null);
  // Mảng được tạo lại mỗi lần render; chỉ dựng lại bản đồ khi nội dung đổi.
  const signature = JSON.stringify({ points, original, markers, byRoad, legs });

  useEffect(() => {
    const data = JSON.parse(signature) as Required<Pick<RouteMapProps, "points" | "markers">> & Pick<RouteMapProps, "original" | "byRoad" | "legs">;
    let map: LeafletMap | undefined;
    let cancelled = false;

    // Leaflet đụng tới `window` ngay khi nạp nên chỉ nạp ở trình duyệt.
    void Promise.all([import("leaflet"), import("@maplibre/maplibre-gl-leaflet")]).then(([{ default: L }, { maplibreGL }]) => {
      if (cancelled || !holder.current) return;
      map = L.map(holder.current, { worldCopyJump: true, maxZoom: 18 });
      map.attributionControl.setPrefix(false);
      maplibreGL({ style: MAP_STYLE }).addTo(map);

      // Đường bay vẽ cong. Đường xe vẽ thẳng trước rồi thay bằng đường thật khi tìm được.
      const line = (stops: (readonly [number, number])[], byRoad: boolean | undefined, options: PolylineOptions) => {
        const drawn = L.polyline((byRoad ? stops : flightArc(stops)).map(latLng), options).addTo(map!);
        if (byRoad) {
          void fetchTruckRoute(stops).then((road) => {
            if (road && !cancelled) drawn.setLatLngs(road.map(latLng));
          });
        }
      };
      if (data.original) line(data.original as (readonly [number, number])[], data.byRoad, { color: "#667085", weight: 2, dashArray: "8 8" });
      if (data.legs) data.legs.forEach((leg) => line(leg.stops, leg.byRoad, { color: "#101828", weight: 3 }));
      else line(data.points.map((p) => p.at), data.byRoad, { color: "#101828", weight: 3, dashArray: data.original ? "10 6" : undefined });

      const pin = (at: readonly [number, number], mark: string, label: string, color: string, detail?: string) => {
        const icon = L.divIcon({
          className: "",
          iconSize: [26, 26],
          html: `<span style="background:${color}" class="flex h-[26px] w-[26px] items-center justify-center rounded-full border-2 border-white text-xs font-bold text-white shadow-md">${mark}</span>`,
        });
        const marker = L.marker(latLng(at), { icon, title: label }).addTo(map!);
        marker.bindTooltip(text(detail ? `${label} · ${detail}` : label), { direction: "top", offset: [0, -14] });
      };
      data.points.forEach((p) => pin(p.at, p.mark, p.label, p.highlight ? "#b7791f" : "#101828", p.detail));
      data.markers.forEach((p) => pin(p.at, p.mark, p.label, "#c0362c"));

      const all = [...data.points, ...data.markers].map((p) => latLng(p.at));
      if (all.length) map.fitBounds(L.latLngBounds(all), { padding: [50, 50], maxZoom: 9 });
      else map.setView([16, 108], 5);
    });

    return () => {
      cancelled = true;
      map?.remove();
    };
  }, [signature]);

  return (
    <div
      ref={holder}
      role="region"
      aria-label={`Bản đồ lộ trình qua ${points.map((p) => p.label).join(", ")}`}
      // `isolate`: giữ các lớp của bản đồ nằm dưới hộp thoại.
      className={cn("isolate z-0 h-[440px] w-full overflow-hidden rounded-[10px] border", className)}
    />
  );
}
