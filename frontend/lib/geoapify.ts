type LngLat = readonly [number, number];

export const GEOAPIFY_KEY = process.env.NEXT_PUBLIC_GEOAPIFY_KEY ?? "";

// Mỗi chặng tìm đường tốn credit nên giữ lại kết quả trong phiên.
const cache = new Map<string, Promise<LngLat[] | null>>();

async function route(waypoints: string, mode: "truck" | "drive"): Promise<LngLat[] | null> {
  const response = await fetch(`https://api.geoapify.com/v1/routing?waypoints=${encodeURIComponent(waypoints)}&mode=${mode}&apiKey=${GEOAPIFY_KEY}`);
  if (!response.ok) return null;
  const data = (await response.json()) as { features?: { geometry: { coordinates: LngLat[][] } }[] };
  return data.features?.[0]?.geometry.coordinates.flat() ?? null;
}

/** Đường bộ đi qua các điểm; `null` nếu không có khóa hoặc không tìm được (khi đó giữ đường thẳng). */
export function fetchTruckRoute(points: readonly LngLat[]): Promise<LngLat[] | null> {
  if (!GEOAPIFY_KEY || points.length < 2) return Promise.resolve(null);
  const waypoints = points.map(([lng, lat]) => `${lat},${lng}`).join("|");
  let result = cache.get(waypoints);
  if (!result) {
    // Điểm nằm trong sân bay hay đường cấm tải thì chế độ xe tải báo không có đường, khi đó lấy đường ô tô.
    result = route(waypoints, "truck")
      .then((road) => road ?? route(waypoints, "drive"))
      .catch(() => null);
    cache.set(waypoints, result);
  }
  return result;
}
