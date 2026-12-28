import { MOCK_CITIES, MOCK_COUNTRIES } from "@/const/mock-locations";
import type { OrderDetail, OrderPlace } from "@/types/domain";

function place(countryName: string, cityName: string, address: string): OrderPlace {
  // countryId trùng danh mục quốc gia mẫu để tra được mã ISO.
  const country = MOCK_COUNTRIES.find((c) => c.nameVi === countryName || (countryName === "UAE" && c.isoCode === "AE"));
  return { countryId: country?.id ?? countryName, countryName, cityId: MOCK_CITIES.find((c) => c.nameVi === cityName)?.id ?? cityName, cityName, address };
}

function order(
  id: string,
  code: string,
  customerName: string,
  status: OrderDetail["status"],
  origin: OrderPlace,
  destination: OrderPlace,
  departure: string,
  quotedPrice: number | null,
  horseCount = 1,
): OrderDetail {
  return {
    id,
    orderCode: code,
    customerId: `customer-${id}`,
    customerName,
    transportType: origin.countryName === destination.countryName ? "DOMESTIC" : "INTERNATIONAL",
    status,
    origin,
    destination,
    requestedDeparture: departure,
    requestedArrival: null,
    horseCount,
    quotedPrice,
    currency: quotedPrice === null ? null : "USD",
    createdAt: "2026-12-03T12:45:00Z",
    updatedAt: "2026-12-03T12:45:00Z",
    specialRequirements: "Ngựa nhạy tiếng ồn, kiểm tra thân nhiệt trước khi lên khoang.",
    rejectReason: null,
    cancelReason: null,
    approvedAt: null,
    specialist: null,
    coordinator: null,
    assignedAt: null,
    horses: [
      {
        horseId: `horse-${id}`,
        horseName: "Midnight Sovereign",
        microchipNo: "985112004819201",
        stallNumber: null,
        specialNote: null,
        preTransportNote: "Thể trạng ổn định, ăn uống bình thường.",
        preTransportPhotoUrls: [],
      },
    ],
  };
}

/** Đơn mẫu đúng cấu trúc backend, dùng khi NEXT_PUBLIC_USE_MOCK=true. */
export const MOCK_ORDER_DETAILS: OrderDetail[] = [
  order("ord-0144", "ORD-2026-0144", "CLB Hoàng Gia", "PENDING",
    place("Việt Nam", "Hà Nội", "Trường đua Sóc Sơn"), place("Nhật Bản", "Tokyo", "Trung tâm Miho"),
    "2026-12-28T01:00:00Z", null),
  order("ord-0145", "ORD-2026-0145", "CLB Thiên Mã", "PENDING",
    place("UAE", "Dubai", "Meydan"), place("Việt Nam", "Hà Nội", "Sóc Sơn"),
    "2026-12-20T01:00:00Z", null, 4),
  order("ord-0143", "ORD-2026-0143", "Trường đua Lam Sơn", "DOC_PROCESSING",
    place("Pháp", "Paris", "Chantilly"), place("UAE", "Dubai", "Meydan"),
    "2026-12-12T06:00:00Z", 25350),
  order("ord-0142", "ORD-2026-0142", "CLB Thiên Mã", "IN_TRANSIT",
    place("Việt Nam", "TP.HCM", "Củ Chi"), place("UAE", "Dubai", "Meydan"),
    "2026-12-06T04:00:00Z", 19600, 2),
  order("ord-0141", "ORD-2026-0141", "Chủ ngựa Minh Tâm", "READY",
    place("Việt Nam", "TP.HCM", "Củ Chi"), place("Việt Nam", "Hà Nội", "Sóc Sơn"),
    "2026-12-09T07:00:00Z", 4200),
  order("ord-0139", "ORD-2026-0139", "CLB Phương Nam", "COMPLETED",
    place("Úc", "Sydney", "Randwick"), place("Việt Nam", "TP.HCM", "Củ Chi"),
    "2026-11-25T01:00:00Z", 18900, 2),
  order("ord-0140", "ORD-2026-0140", "CLB Thiên Mã", "DOC_PROCESSING",
    place("Việt Nam", "Hà Nội", "Sóc Sơn"), place("Pháp", "Paris", "Chantilly"),
    "2026-12-15T01:00:00Z", 22800, 2),
];

Object.assign(MOCK_ORDER_DETAILS.find((o) => o.id === "ord-0142")!, { requestedArrival: "2026-12-07T09:00:00Z" });
Object.assign(MOCK_ORDER_DETAILS.find((o) => o.id === "ord-0142")!.horses[0], { stallNumber: "A1", specialNote: "Che mắt khi lên khoang, cho uống nước mỗi 4 giờ." });

// Đơn đã qua bước duyệt thì có người phụ trách.
const SPECIALIST = { id: "11111111-1111-4111-8111-111111111102", fullName: "Nguyễn Thảo Vy", email: "specialist@umastar.local", role: "TRANSPORT_SPECIALIST" as const };
const COORDINATOR = { id: "11111111-1111-4111-8111-111111111103", fullName: "Lê Hoàng Nam", email: "coordinator@umastar.local", role: "FLEET_COORDINATOR" as const };
MOCK_ORDER_DETAILS.filter((o) => o.status !== "PENDING").forEach((o) => {
  o.specialist = SPECIALIST;
  o.coordinator ??= COORDINATOR;
  o.approvedAt ??= o.createdAt;
  o.assignedAt ??= o.approvedAt;
});
MOCK_ORDER_DETAILS.filter((o) => o.id === "ord-0143").forEach((o) => {
  o.horseCount = 2;
  o.horses = [
    ["h5", "Storm Dancer", "985112004819209"],
    ["h6", "Desert Mirage", "985112004819215"],
  ].map(([horseId, horseName, microchipNo]) => ({ ...o.horses[0], horseId, horseName, microchipNo }));
});

const PHOTOS = Array<string>(5).fill("/images/app-backdrop.jpg"); // 5 là tối đa backend cho mỗi ngựa

Object.assign(MOCK_ORDER_DETAILS[0], {
  customerId: "c0",
  horseCount: 2,
  requestedDeparture: "2026-12-18T01:00:00Z",
  requestedArrival: "2026-12-20T05:30:00Z",
  createdAt: "2026-12-03T12:45:00Z",
  specialRequirements:
    "Hai ngựa nhạy tiếng ồn động cơ, ưu tiên bố trí chuồng sát nhau và kiểm tra thân nhiệt trước khi lên khoang bay.",
  origin: place("Việt Nam", "Hà Nội", "Trường đua Hoàng Gia Sóc Sơn, Hà Nội"),
  destination: place("Nhật Bản", "Tokyo", "Trung tâm Huấn luyện Miho, Ibaraki"),
  horses: [
    {
      horseId: "h1",
      horseName: "Midnight Sovereign",
      microchipNo: "985112004819201",
      stallNumber: null,
      specialNote: null,
      preTransportNote: "Thể trạng ổn định, ăn uống bình thường, không trầy xước chân trước khi lên xe.",
      preTransportPhotoUrls: PHOTOS,
    },
    {
      horseId: "h3",
      horseName: "Champagne Comet",
      microchipNo: "985112004819202",
      stallNumber: null,
      specialNote: null,
      preTransportNote: "Tâm lý bình tĩnh, đã làm quen thùng vận chuyển hàng không.",
      preTransportPhotoUrls: PHOTOS,
    },
  ],
});
