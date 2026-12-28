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

export interface Place {
  name: string;
  latitude: number;
  longitude: number;
}

const NON_LATIN = /[^\p{Script=Latin}\p{N}\p{P}\p{S}\p{Z}\p{M}]/u;

async function geocode(path: string, lang: "vi" | "en" = "vi"): Promise<Place[]> {
  if (!GEOAPIFY_KEY) return [];
  const response = await fetch(`https://api.geoapify.com/v1/geocode/${path}&lang=${lang}&format=json&apiKey=${GEOAPIFY_KEY}`);
  if (!response.ok) return [];
  const data = (await response.json()) as { results?: { formatted: string; lat: number; lon: number }[] };
  // Nơi chưa có tên tiếng Việt trả về chữ bản địa, khi đó lấy tên tiếng Anh.
  if (lang === "vi" && data.results?.some((item) => NON_LATIN.test(item.formatted))) return geocode(path, "en");
  // Phần nào vẫn chỉ có chữ bản địa (tên đường, phường) thì bỏ khỏi địa chỉ.
  const readable = (text: string) => text.split(", ").filter((part) => !NON_LATIN.test(part)).join(", ") || text;
  // Backend giới hạn tên địa điểm 255 ký tự.
  return (data.results ?? []).map((item) => ({ name: readable(item.formatted).slice(0, 255), latitude: item.lat, longitude: item.lon }));
}

export const searchPlaces = (text: string) => geocode(`autocomplete?text=${encodeURIComponent(text)}&limit=5`);

/** Tên của một điểm bấm trên bản đồ; `null` nếu không tra được. */
export const placeAt = (latitude: number, longitude: number) =>
  geocode(`reverse?lat=${latitude}&lon=${longitude}`).then((places) => places[0]?.name ?? null);
