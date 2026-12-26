/** Toạ độ [kinh độ, vĩ độ] của các điểm dùng trên bản đồ; API điểm dừng chỉ trả tên. */
export const PLACE_COORDINATES: Record<string, readonly [number, number]> = {
  "Hà Nội": [105.8, 21.22],
  "TP. Hồ Chí Minh": [106.66, 10.82],
  "Đà Nẵng": [108.2, 16.04],
  Dubai: [55.16, 24.9],
  "Phnom Pênh": [104.84, 11.55],
  Paris: [2.55, 49.01],
  Tokyo: [140.39, 35.77],
  Sydney: [151.18, -33.95],
};

export function coordinatesOf(name: string): readonly [number, number] | undefined {
  const key = Object.keys(PLACE_COORDINATES).find((place) => name.includes(place));
  if (key) return PLACE_COORDINATES[key];
  if (name.includes("Tân Sơn Nhất") || name.includes("TP.HCM")) return PLACE_COORDINATES["TP. Hồ Chí Minh"];
  return undefined;
}

/** Tọa độ một điểm dừng: lấy từ máy chủ, thiếu thì tra theo tên. */
export function stopCoordinates(stop: { latitude: number | null; longitude: number | null; locationName: string }) {
  return stop.latitude !== null && stop.longitude !== null ? ([stop.longitude, stop.latitude] as const) : coordinatesOf(stop.locationName);
}
