import type { Map as LeafletMap } from "leaflet";
import { GEOAPIFY_KEY } from "@/lib/geoapify";

// Chưa khai khóa Geoapify thì dùng nền OpenFreeMap.
export const MAP_STYLE = GEOAPIFY_KEY
  ? `https://maps.geoapify.com/v1/styles/osm-bright/style.json?apiKey=${GEOAPIFY_KEY}`
  : "https://tiles.openfreemap.org/styles/liberty";

/** Nền bản đồ không ghi tên hai quần đảo ở mức thu nhỏ nên tự đặt nhãn, luôn hiện ở mọi mức phóng. */
export function labelIslands(L: typeof import("leaflet"), map: LeafletMap) {
  const islands: [string, [number, number]][] = [
    ["Quần đảo Hoàng Sa (Việt Nam)", [16.5, 112]],
    ["Quần đảo Trường Sa (Việt Nam)", [9.6, 113.6]],
  ];
  islands.forEach(([name, at]) =>
    L.marker(at, {
      interactive: false,
      keyboard: false,
      icon: L.divIcon({
        className: "",
        iconSize: [96, 28],
        html: `<span class="block text-center text-[10px] font-semibold leading-tight text-primary [text-shadow:0_0_3px_#fff,0_0_3px_#fff]">${name}</span>`,
      }),
    }).addTo(map),
  );
}

/** Chuyển sang [vĩ độ, kinh độ] của Leaflet. */
export const latLng = ([lng, lat]: readonly [number, number]): [number, number] => [lat, lng];
