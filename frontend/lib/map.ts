import { GEOAPIFY_KEY } from "@/lib/geoapify";

// Chưa khai khóa Geoapify thì dùng nền OpenFreeMap.
export const MAP_STYLE = GEOAPIFY_KEY
  ? `https://maps.geoapify.com/v1/styles/osm-bright/style.json?apiKey=${GEOAPIFY_KEY}`
  : "https://tiles.openfreemap.org/styles/liberty";

/** Chuyển sang [vĩ độ, kinh độ] của Leaflet. */
export const latLng = ([lng, lat]: readonly [number, number]): [number, number] => [lat, lng];
