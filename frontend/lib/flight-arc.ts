type LngLat = readonly [number, number];

/** Nối các điểm bằng cung cong nhẹ về phía bắc (minh họa đường bay, không phải đường bay thật). */
export function flightArc(stops: readonly LngLat[]): LngLat[] {
  return stops.flatMap((to, index) => {
    if (index === 0) return [to];
    const from = stops[index - 1];
    const lift = Math.abs(to[0] - from[0]) * 0.12;
    return Array.from({ length: 32 }, (_, i): LngLat => {
      const t = (i + 1) / 32;
      return [from[0] + (to[0] - from[0]) * t, from[1] + (to[1] - from[1]) * t + lift * 4 * t * (1 - t)];
    });
  });
}
