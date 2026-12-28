import type { Map as LeafletMap } from "leaflet";
import { GEOAPIFY_KEY } from "@/lib/geoapify";

// Chưa khai khóa Geoapify thì dùng nền OpenFreeMap.
export const MAP_STYLE = GEOAPIFY_KEY
  ? `https://maps.geoapify.com/v1/styles/osm-bright/style.json?apiKey=${GEOAPIFY_KEY}`
  : "https://tiles.openfreemap.org/styles/liberty";

/** Nền bản đồ không ghi tên hai quần đảo ở mức thu nhỏ nên tự đặt nhãn, luôn hiện ở mọi mức phóng. */
export function labelIslands(L: typeof import("leaflet"), map: LeafletMap) {
  // Nhãn trên nhích lên, nhãn dưới nhích xuống để không dính nhau khi thu nhỏ.
  const islands: [string, [number, number], string][] = [
    ["Hoàng Sa", [16.5, 112], "-translate-y-3/4"],
    ["Trường Sa", [9.6, 113.6], "-translate-y-1/4"],
  ];
  const labels = islands.map(([name, at, shift]) => ({ name, shift, marker: L.marker(at, { interactive: false, keyboard: false, zIndexOffset: -1000 }) }));
  // Nhãn trải về phía biển để không đè lên ghim trên đất liền; thu nhỏ thì rút gọn tên.
  const draw = () => {
    const near = map.getZoom() >= 5;
    labels.forEach(({ name, shift, marker }) =>
      marker.setIcon(
        L.divIcon({
          className: "",
          iconSize: [0, 0],
          html: `<span class="absolute left-0 top-0 block ${shift} whitespace-nowrap rounded bg-uma-white/80 px-1 font-semibold leading-tight text-primary ${near ? "text-[11px]" : "text-[9px]"}">${near ? "Quần đảo " : ""}${name}<br>(Việt Nam)</span>`,
        }),
      ),
    );
  };
  draw();
  labels.forEach(({ marker }) => marker.addTo(map));
  map.on("zoomend", draw);
}

/** Chuyển sang [vĩ độ, kinh độ] của Leaflet. */
export const latLng = ([lng, lat]: readonly [number, number]): [number, number] => [lat, lng];
