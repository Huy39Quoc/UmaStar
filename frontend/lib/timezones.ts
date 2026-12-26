// Trình duyệt còn trả tên cũ "Asia/Saigon".
const ZONES = Intl.supportedValuesOf("timeZone").map((zone) => (zone === "Asia/Saigon" ? "Asia/Ho_Chi_Minh" : zone));

/** Danh sách múi giờ IANA, luôn gồm giá trị đang lưu. */
export function timezoneOptions(current: string): string[] {
  return current && !ZONES.includes(current) ? [current, ...ZONES] : ZONES;
}
