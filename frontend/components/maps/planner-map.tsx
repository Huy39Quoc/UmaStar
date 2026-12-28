"use client";

import { useEffect, useRef, useState } from "react";
import type { LayerGroup, Map as LeafletMap } from "leaflet";
import "leaflet/dist/leaflet.css";
import "maplibre-gl/dist/maplibre-gl.css";
import type { PlannerMapProps } from "@/interfaces/trip";
import { flightArc } from "@/lib/flight-arc";
import { fetchTruckRoute } from "@/lib/geoapify";
import { labelIslands, latLng, MAP_STYLE } from "@/lib/map";

/** Bản đồ lập lộ trình: bấm để thêm điểm, kéo ghim để chỉnh, bấm đường để chọn chặng. */
export function PlannerMap(props: PlannerMapProps) {
  const holder = useRef<HTMLDivElement>(null);
  const [ready, setReady] = useState<{ L: typeof import("leaflet"); map: LeafletMap; layer: LayerGroup }>();
  // Sự kiện của Leaflet gắn một lần nên đọc hàm mới nhất qua ref.
  const latest = useRef(props);
  useEffect(() => {
    latest.current = props;
  });

  useEffect(() => {
    let map: LeafletMap | undefined;
    let cancelled = false;
    void Promise.all([import("leaflet"), import("@maplibre/maplibre-gl-leaflet")]).then(([{ default: L }, { maplibreGL }]) => {
      if (cancelled || !holder.current) return;
      map = L.map(holder.current, { worldCopyJump: true, maxZoom: 18, zoomSnap: 0.25 }).setView([16, 106], 5);
      map.attributionControl.setPrefix(false);
      maplibreGL({ style: MAP_STYLE }).addTo(map);
      labelIslands(L, map);
      map.on("click", (event) => {
        const { lat, lng } = event.latlng.wrap();
        if (latest.current.editable) latest.current.onPick(lat, lng);
      });
      setReady({ L, map, layer: L.layerGroup().addTo(map) });
    });
    return () => {
      cancelled = true;
      map?.remove();
      // Next giữ trang ở dạng ẩn: state còn nguyên, phải bỏ bản đồ đã hủy.
      setReady(undefined);
    };
  }, []);

  const { legs, activeId, editable } = props;
  const drawing = JSON.stringify({ legs, activeId, editable });

  useEffect(() => {
    if (!ready) return;
    const { L, layer } = ready;
    let stale = false;
    layer.clearLayers();
    const data = JSON.parse(drawing) as Pick<PlannerMapProps, "legs" | "activeId" | "editable">;
    // Chặng đang chọn vẽ sau cùng để nằm trên.
    const ordered = [...data.legs].sort((a, b) => Number(a.id === data.activeId) - Number(b.id === data.activeId));
    ordered.forEach((leg) => {
      const active = leg.id === data.activeId;
      const stops = leg.stops.map((stop) => stop.at);
      const line = L.polyline((leg.byRoad ? stops : flightArc(stops)).map(latLng), {
        color: active ? "#101828" : "#98a2b3",
        weight: active ? 4 : 3,
        dashArray: leg.byRoad ? undefined : "8 8",
        bubblingMouseEvents: false,
      })
        .on("click", () => latest.current.onSelectLeg(leg.id))
        .addTo(layer);
      if (leg.byRoad) {
        void fetchTruckRoute(stops).then((road) => {
          if (road && !stale) line.setLatLngs(road.map(latLng));
        });
      }
      leg.stops.forEach((stop) => {
        const icon = L.divIcon({
          className: "",
          iconSize: [28, 28],
          html: `<span style="background:${active ? "#101828" : "#98a2b3"}" class="flex h-[28px] w-[28px] items-center justify-center rounded-full border-2 border-white text-xs font-bold text-white shadow-md">${stop.mark}</span>`,
        });
        const marker = L.marker(latLng(stop.at), { icon, title: stop.label, draggable: active && data.editable, zIndexOffset: active ? 100 : 0 });
        const tip = document.createElement("span");
        tip.textContent = stop.label;
        marker.bindTooltip(tip, { direction: "top", offset: [0, -14] });
        marker.on("click", () => latest.current.onSelectLeg(leg.id));
        marker.on("dragend", () => {
          const { lat, lng } = marker.getLatLng().wrap();
          latest.current.onMove(stop.id, lat, lng);
        });
        marker.addTo(layer);
      });
    });
    return () => {
      stale = true;
    };
  }, [ready, drawing]);

  // Chỉ canh lại khung nhìn khi đổi chặng hoặc thêm, bớt điểm; kéo ghim thì giữ nguyên.
  const framing = `${activeId}:${legs.find((leg) => leg.id === activeId)?.stops.length ?? 0}`;
  useEffect(() => {
    if (!ready) return;
    const current = latest.current;
    const active = current.legs.find((leg) => leg.id === current.activeId);
    const points = (active?.stops.length ? active.stops : current.legs.flatMap((leg) => leg.stops)).map((stop) => latLng(stop.at));
    if (points.length) ready.map.fitBounds(ready.L.latLngBounds(points), { paddingTopLeft: [70, 70], paddingBottomRight: [130, 70], maxZoom: 12 });
  }, [ready, framing]);

  return (
    <div
      ref={holder}
      role="region"
      aria-label="Bản đồ lập lộ trình"
      // `isolate`: giữ các lớp của bản đồ nằm dưới hộp thoại.
      className="isolate z-0 h-full min-h-[420px] w-full overflow-hidden rounded-[15px] border"
    />
  );
}
