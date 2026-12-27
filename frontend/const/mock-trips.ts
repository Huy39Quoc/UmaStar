import { MOCK_USERS } from "@/const/mock-users";
import { MOCK_VEHICLES } from "@/const/mock-vehicles";
import type { AssignmentRole, HorseConditionLog, StopType, Trip, TripStop } from "@/types/trip";

// Giờ tính từ lúc mở trang để kế hoạch mẫu không bị coi là đã quá hạn.
const HOUR = 3_600_000;
const base = Math.ceil(Date.now() / HOUR) * HOUR;
const at = (hours: number) => new Date(base + hours * HOUR).toISOString();

const vehicle = (code: string) => MOCK_VEHICLES.find((item) => item.codeOrPlate === code)!;

const stops = (tripId: string, items: [StopType, string, number, number, number, boolean?][]): TripStop[] =>
  items.map(([stopType, locationName, hours, latitude, longitude, arrived], index) => ({
    id: `${tripId}-s${index + 1}`,
    sequenceNo: index + 1,
    stopType,
    customTypeName: null,
    locationName,
    cityId: null,
    latitude,
    longitude,
    plannedArrival: at(hours),
    plannedDeparture: null,
    actualArrival: arrived ? at(hours) : null,
    status: !arrived ? "PENDING" : stopType === "CUSTOMS" ? "CLEARED" : "ARRIVED",
  }));

const crew = (tripId: string, roles: AssignmentRole[]) =>
  roles.map((assignmentRole) => {
    const user = MOCK_USERS.find((item) => item.role === assignmentRole && item.status === "ACTIVE")!;
    return { id: `${tripId}-${assignmentRole}`, userId: user.id, fullName: user.fullName, phone: user.phone, assignmentRole };
  });

export const MOCK_TRIP_PLANS: Trip[] = [
  {
    id: "trip-0142",
    orderId: "ord-0142",
    orderCode: "ORD-2026-0142",
    sequenceNo: 2,
    vehicle: vehicle("STALL-EK-09A"),
    flightNumber: "EK 393",
    plannedStart: at(-6),
    plannedEnd: at(8),
    status: "IN_TRANSIT",
    confirmed: true,
    cancelReason: null,
    stops: stops("trip-0142", [
      ["ORIGIN", "Sân bay Tân Sơn Nhất", -6, 10.82, 106.66, true],
      ["CUSTOMS", "Hải quan xuất cảnh SGN", -4, 10.82, 106.66, true],
      ["CUSTOMS", "Hải quan quá cảnh Bangkok", -1, 13.69, 100.75],
      ["TRANSIT", "Sân bay Phnom Pênh", 1, 11.55, 104.84],
      ["DESTINATION", "Sân bay Al Maktoum, Dubai", 8, 24.9, 55.16],
    ]),
    assignments: crew("trip-0142", ["ESCORT"]),
  },
  {
    id: "trip-0139",
    orderId: "ord-0139",
    orderCode: "ORD-2026-0139",
    sequenceNo: 1,
    vehicle: vehicle("51D-882.41"),
    flightNumber: null,
    plannedStart: at(-80),
    plannedEnd: at(-50),
    status: "DELIVERED",
    confirmed: true,
    cancelReason: null,
    stops: stops("trip-0139", [
      ["ORIGIN", "Sân bay Tân Sơn Nhất", -80, 10.82, 106.66, true],
      ["DESTINATION", "Trang trại Củ Chi, TP.HCM", -50, 10.97, 106.49, true],
    ]),
    assignments: crew("trip-0139", ["ESCORT", "DRIVER"]),
  },
  {
    id: "trip-0143b",
    orderId: "ord-0143",
    orderCode: "ORD-2026-0143",
    sequenceNo: 2,
    vehicle: vehicle("DXB-48213"),
    flightNumber: null,
    plannedStart: at(139),
    plannedEnd: at(142),
    status: "PLANNED",
    confirmed: false,
    cancelReason: null,
    stops: stops("trip-0143b", [
      ["ORIGIN", "Sân bay Al Maktoum (DWC)", 139, 24.9, 55.16],
      ["DESTINATION", "Trường đua Meydan, Dubai", 142, 25.157, 55.307],
    ]),
    assignments: crew("trip-0143b", ["ESCORT"]),
  },
  {
    id: "trip-0141",
    orderId: "ord-0141",
    orderCode: "ORD-2026-0141",
    sequenceNo: 1,
    vehicle: vehicle("29H-409.12"),
    flightNumber: null,
    plannedStart: at(48),
    plannedEnd: at(84),
    status: "PLANNED",
    confirmed: true,
    cancelReason: null,
    stops: stops("trip-0141", [
      ["ORIGIN", "Trang trại Củ Chi, TP.HCM", 48, 10.97, 106.49],
      ["REST", "Trạm nghỉ Đà Nẵng", 66, 16.04, 108.2],
      ["DESTINATION", "Trường đua Sóc Sơn, Hà Nội", 84, 21.26, 105.85],
    ]),
    assignments: crew("trip-0141", ["ESCORT", "DRIVER"]),
  },
  {
    id: "trip-0143",
    orderId: "ord-0143",
    orderCode: "ORD-2026-0143",
    sequenceNo: 1,
    vehicle: vehicle("STALL-EK-09A"),
    flightNumber: "EK 073",
    plannedStart: at(120),
    plannedEnd: at(137),
    status: "PLANNED",
    confirmed: false,
    cancelReason: null,
    stops: stops("trip-0143", [
      ["ORIGIN", "Kho hàng không CDG, Paris", 120, 49.01, 2.55],
      ["CUSTOMS", "Hải quan xuất cảnh CDG", 122, 49.01, 2.57],
      ["TRANSIT", "Sân bay quốc tế Dubai (DXB)", 134, 25.25, 55.36],
      ["DESTINATION", "Sân bay Al Maktoum (DWC), trạm kiểm dịch", 137, 24.9, 55.16],
    ]),
    assignments: crew("trip-0143", ["ESCORT"]),
  },
];

const condition = (id: string, horseId: string, horseName: string, hours: number, note: string): HorseConditionLog => ({
  id,
  horseId,
  horseName,
  stage: "IN_TRANSIT",
  condition: "STABLE",
  note,
  photoUrls: [],
  recordedByName: "Võ Khánh Linh",
  recordedAt: at(hours),
});

/** Nhật ký sức khỏe theo chuyến, mới nhất ở trên. */
export const MOCK_HORSE_CONDITIONS: Record<string, HorseConditionLog[]> = {
  "trip-088": [condition("hc3", "horse-ord-0142", "Midnight Sovereign", -2, "Hơi hồi hộp khi máy bay rung, đã bổ sung nước và ổn định lại.")],
  "trip-0142": [
    condition("hc2", "horse-ord-0142", "Midnight Sovereign", -1, "Ăn uống bình thường."),
    condition("hc1", "horse-ord-0142", "Midnight Sovereign", -5, "Thân nhiệt bình thường."),
  ],
};
