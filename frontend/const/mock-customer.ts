import { MOCK_CITIES, MOCK_COUNTRIES } from "@/const/mock-locations";
import type { CustomerHandover, CustomerNotification, CustomerProfile, CustomerTrip } from "@/types/customer";
import type { ApprovalStatus, DocType, OrderDetail, OrderPlace } from "@/types/domain";
import type { DocumentChecklist, Horse, LegalDocument } from "@/types/manager";
import type { HorseConditionLog, StopType } from "@/types/trip";

/**
 * Dữ liệu mẫu của một khách hàng, tách khỏi dữ liệu mẫu của nhân viên.
 * Giờ tính từ lúc mở trang để chuyến đang chạy luôn khớp với hôm nay.
 */
const HOUR = 3_600_000;
const base = Math.floor(Date.now() / HOUR) * HOUR;
const at = (hours: number) => new Date(base + hours * HOUR).toISOString();
const day = (days: number) => at(days * 24).slice(0, 10);

const STILLS = "https://res.cloudinary.com/dnffwtznl/video/upload";
const still = (transform: string) => `${STILLS}/so_4,${transform}/w_900,q_auto/v1796143581/12182534-hd_1920_1080_60fps_unlofk.jpg`;
const PHOTO = {
  cream: still("c_crop,x_430,y_290,w_480,h_600"),
  buckskin: still("c_crop,x_720,y_380,w_560,h_640"),
  dark: still("c_crop,x_1430,y_60,w_490,h_600"),
};

const horse = (id: string, name: string, chip: string, rest: Partial<Horse>): Horse => ({
  id,
  ownerName: "CLB Thiên Mã",
  name,
  microchipNo: chip,
  breed: "Thoroughbred",
  sex: "STALLION",
  weightKg: 480,
  passportNo: null,
  birthDate: null,
  color: null,
  healthNotes: null,
  ...rest,
});

export const MOCK_MY_HORSES: Horse[] = [
  horse("my-h1", "Midnight Sovereign", "985112004819301", { passportNo: "FEI-VN-2023-118", birthDate: "2019-05-07", color: "Hạt dẻ", weightKg: 492, healthNotes: "Nhạy cảm với tiếng ồn động cơ." }),
  horse("my-h2", "Golden Eclipse", "985112004819302", { passportNo: "FEI-VN-2024-207", sex: "MARE", birthDate: "2021-02-19", color: "Vàng cát", weightKg: 455 }),
  horse("my-h3", "Storm Dancer", "985112004819303", { passportNo: "FEI-VN-2025-041", birthDate: "2021-04-14", color: "Nâu đỏ", weightKg: 485 }),
  horse("my-h4", "Desert Mirage", "985112004819304", { passportNo: "FEI-VN-2024-512", sex: "GELDING", birthDate: "2020-03-02", color: "Xám", weightKg: 472, healthNotes: "Cần uống nước định kỳ trên chặng dài." }),
  horse("my-h5", "Bạch Mã", "985112004819305", { breed: "Arabian", sex: "MARE", birthDate: "2018-09-23", color: "Trắng kem", weightKg: 438 }),
  horse("my-h6", "Champagne Comet", "985112004819306", { sex: "FILLY", birthDate: "2024-01-11", color: "Champagne", weightKg: 402 }),
];

function place(iso: string, city: string, address: string): OrderPlace {
  const country = MOCK_COUNTRIES.find((item) => item.isoCode === iso)!;
  const found = MOCK_CITIES.find((item) => item.nameVi === city)!;
  return { countryId: country.id, countryName: iso === "AE" ? "UAE" : (country.nameVi ?? country.name), cityId: found.id, cityName: city, address };
}

const orderHorse = (id: string, photos: string[], stallNumber: string | null, note: string | null = null) => {
  const found = MOCK_MY_HORSES.find((item) => item.id === id)!;
  return { horseId: id, horseName: found.name, microchipNo: found.microchipNo, stallNumber, specialNote: note, preTransportNote: "Thể trạng ổn định, ăn uống bình thường.", preTransportPhotoUrls: photos };
};

const SPECIALIST = { id: "11111111-1111-4111-8111-111111111102", fullName: "Nguyễn Thảo Vy", email: "specialist@umastar.local", role: "TRANSPORT_SPECIALIST" as const };
const COORDINATOR = { id: "11111111-1111-4111-8111-111111111103", fullName: "Lê Hoàng Nam", email: "coordinator@umastar.local", role: "FLEET_COORDINATOR" as const };

function order(
  id: string,
  status: OrderDetail["status"],
  origin: OrderPlace,
  destination: OrderPlace,
  [departure, arrival, created]: [number, number, number],
  horses: OrderDetail["horses"],
  rest: Partial<OrderDetail> = {},
): OrderDetail {
  const waiting = status === "PENDING";
  return {
    id,
    orderCode: `ORD-2026-0${id.slice(-3)}`,
    customerId: "my-customer",
    customerName: "CLB Thiên Mã",
    transportType: origin.countryId === destination.countryId ? "DOMESTIC" : "INTERNATIONAL",
    status,
    origin,
    destination,
    requestedDeparture: at(departure),
    requestedArrival: at(arrival),
    horseCount: horses.length,
    quotedPrice: null,
    currency: null,
    createdAt: at(created),
    updatedAt: at(created),
    specialRequirements: null,
    rejectReason: null,
    cancelReason: null,
    approvedAt: waiting ? null : at(created + 20),
    specialist: waiting ? null : SPECIALIST,
    coordinator: waiting ? null : COORDINATOR,
    assignedAt: waiting ? null : at(created + 20),
    horses,
    ...rest,
  };
}

const HCM = place("VN", "TP. Hồ Chí Minh", "Trại ngựa Củ Chi");
const HANOI = place("VN", "Hà Nội", "Trường đua Sóc Sơn");

export const MOCK_MY_ORDERS: OrderDetail[] = [
  order("my-242", "IN_TRANSIT", HCM, place("AE", "Dubai", "Trường đua Meydan"), [-20, 12, -400],
    [orderHorse("my-h1", [PHOTO.dark], "A1", "Kiểm tra thân nhiệt trước khi lên khoang."), orderHorse("my-h2", [PHOTO.buckskin], "A2")],
    { quotedPrice: 19600, currency: "USD", specialRequirements: "Hai ngựa ở chuồng sát nhau, giữ khoang 18–20°C." }),
  order("my-240", "DOC_PROCESSING", HANOI, place("FR", "Paris", "Trung tâm Chantilly"), [24 * 11, 24 * 12, -120],
    [orderHorse("my-h3", [], null), orderHorse("my-h4", [], null)],
    { quotedPrice: 22800, currency: "USD" }),
  order("my-247", "PENDING", HANOI, place("JP", "Tokyo", "Trung tâm huấn luyện Miho"), [24 * 24, 24 * 25, -18],
    [orderHorse("my-h1", [PHOTO.dark], null)]),
  order("my-236", "DELIVERED", HCM, HANOI, [-90, -52, -500], [orderHorse("my-h5", [PHOTO.cream], "B1")], { quotedPrice: 4200, currency: "USD" }),
  order("my-221", "COMPLETED", HANOI, place("AU", "Sydney", "Trường đua Randwick"), [-24 * 60, -24 * 59, -24 * 80],
    [orderHorse("my-h2", [PHOTO.buckskin], "A1")], { quotedPrice: 24100, currency: "USD" }),
];

const doc = (id: string, docType: DocType, approvalStatus: ApprovalStatus, rest: Partial<LegalDocument> = {}): LegalDocument => ({
  id,
  docType,
  docTypeOther: null,
  approvalStatus,
  docNumber: null,
  fileUrl: null,
  issueDate: null,
  expiryDate: null,
  rejectReason: null,
  agency: null,
  agencyRefNo: null,
  uploadedByName: null,
  verifiedByName: null,
  submittedAt: null,
  approvedAt: null,
  ...rest,
});

const DOCS: DocType[] = ["HORSE_PASSPORT", "VACCINATION_CERT", "HEALTH_CERT", "IMPORT_PERMIT"];
const approved = (orderId: string, types = DOCS): DocumentChecklist["horses"] =>
  MOCK_MY_ORDERS.find((item) => item.id === orderId)!.horses.map((item) => ({
    horseId: item.horseId,
    horseName: item.horseName,
    documents: types.map((type) => doc(`${orderId}-${item.horseId}-${type}`, type, "APPROVED", { docNumber: `${type.slice(0, 3)}-2026-118`, fileUrl: PHOTO.cream, issueDate: day(-60), expiryDate: day(300) })),
  }));

export const MOCK_MY_DOCUMENTS: Record<string, DocumentChecklist["horses"]> = {
  "my-242": approved("my-242"),
  "my-236": approved("my-236", ["HORSE_PASSPORT", "VACCINATION_CERT"]),
  "my-221": approved("my-221"),
  "my-240": [
    {
      horseId: "my-h3",
      horseName: "Storm Dancer",
      documents: [
        doc("my-d1", "HORSE_PASSPORT", "APPROVED", { docNumber: "FEI-VN-2025-041", fileUrl: PHOTO.cream, expiryDate: day(700) }),
        doc("my-d2", "VACCINATION_CERT", "UNDER_REVIEW", { docNumber: "VAC-2026-310", fileUrl: PHOTO.cream, expiryDate: day(280), agency: "QUARANTINE_UNIT", agencyRefNo: "QU-4418", issueDate: day(-80), submittedAt: at(-60), uploadedByName: "Nguyễn Văn An" }),
        doc("my-d3", "IMPORT_PERMIT", "REJECTED", { docNumber: "IMP-FR-2026-09", fileUrl: PHOTO.cream, rejectReason: "Trang 2 thiếu dấu của trạm kiểm dịch Paris CDG." }),
      ],
    },
    {
      horseId: "my-h4",
      horseName: "Desert Mirage",
      documents: [
        doc("my-d4", "HORSE_PASSPORT", "APPROVED", { docNumber: "FEI-VN-2024-512", fileUrl: PHOTO.cream, expiryDate: day(420) }),
        doc("my-d5", "VACCINATION_CERT", "SUBMITTED", { docNumber: "VAC-2026-198", fileUrl: PHOTO.cream, expiryDate: day(250), submittedAt: at(-30) }),
        doc("my-d6", "IMPORT_PERMIT", "MISSING"),
      ],
    },
  ],
};

type StopSeed = [type: StopType, name: string, latitude: number, longitude: number, hours: number, passed?: boolean];

function trip(id: string, orderId: string, sequenceNo: number, status: CustomerTrip["status"], vehicle: string, seeds: StopSeed[]): CustomerTrip {
  const stops: CustomerTrip["stops"] = seeds.map(([stopType, locationName, latitude, longitude, hours, passed], index) => ({
    id: `${id}-s${index + 1}`,
    sequenceNo: index + 1,
    stopType,
    customTypeName: null,
    plannedDeparture: null,
    actualDeparture: null,
    locationName,
    latitude,
    longitude,
    plannedArrival: at(hours),
    actualArrival: passed ? at(hours) : null,
    status: !passed ? "PENDING" : stopType === "CUSTOMS" || stopType === "QUARANTINE" ? "CLEARED" : "ARRIVED",
  }));
  const last = [...stops].reverse().find((stop) => stop.actualArrival);
  const moving = status === "IN_TRANSIT";
  return {
    tripId: id,
    sequenceNo,
    status,
    vehicleCodeOrPlate: vehicle,
    plannedStart: at(seeds[0][4]),
    plannedEnd: at(seeds[seeds.length - 1][4]),
    actualStart: seeds[0][5] ? at(seeds[0][4]) : null,
    actualEnd: status === "DELIVERED" ? at(seeds[seeds.length - 1][4]) : null,
    currentLat: moving ? (last?.latitude ?? null) : null,
    currentLng: moving ? (last?.longitude ?? null) : null,
    lastLocationAt: moving ? (last?.actualArrival ?? null) : null,
    stops,
    path: [],
    openIncidents: [],
    statusLogs: stops.flatMap((stop, index) =>
      stop.actualArrival
        ? [{
            id: `${stop.id}-log`,
            stopId: stop.id,
            photoUrl: stop.status === "CLEARED" ? PHOTO.cream : null,
            stopLocationName: stop.locationName,
            status: index === 0 ? "DEPARTED" : stop.status === "CLEARED" ? "CUSTOMS_CLEARED" : index === stops.length - 1 ? "DELIVERED" : "ARRIVED_STOP",
            reportedByName: "Võ Khánh Linh",
            reportedAt: stop.actualArrival,
            note: stop.status === "CLEARED" ? "Đã kiểm tra giấy tờ và niêm phong khoang." : null,
          } as const]
        : [],
    ),
  };
}

export const MOCK_MY_TRIPS: Record<string, CustomerTrip[]> = {
  "my-242": [
    trip("my-t1", "my-242", 1, "DELIVERED", "29H-409.12", [
      ["ORIGIN", "Trại ngựa Củ Chi", 10.9733, 106.4933, -20, true],
      ["DESTINATION", "Sân bay Tân Sơn Nhất", 10.8125, 106.665, -17, true],
    ]),
    trip("my-t2", "my-242", 2, "IN_TRANSIT", "STALL-EK-09A", [
      ["ORIGIN", "Sân bay Tân Sơn Nhất", 10.8125, 106.665, -9, true],
      ["CUSTOMS", "Hải quan quá cảnh Bangkok", 13.69, 100.7501, -4, true],
      ["DESTINATION", "Sân bay Al Maktoum", 24.8964, 55.1614, 5],
    ]),
    trip("my-t3", "my-242", 3, "PLANNED", "DXB-48213", [
      ["ORIGIN", "Sân bay Al Maktoum", 24.8964, 55.1614, 7],
      ["QUARANTINE", "Trạm kiểm dịch Dubai", 25.0512, 55.2301, 9],
      ["DESTINATION", "Trường đua Meydan", 25.1575, 55.3035, 12],
    ]),
  ],
  "my-236": [
    trip("my-t4", "my-236", 1, "DELIVERED", "51D-882.41", [
      ["ORIGIN", "Trại ngựa Củ Chi", 10.9733, 106.4933, -90, true],
      ["REST", "Trạm nghỉ Đà Nẵng", 16.0544, 108.2022, -72, true],
      ["DESTINATION", "Trường đua Sóc Sơn", 21.2571, 105.8486, -52, true],
    ]),
  ],
  "my-221": [
    trip("my-t5", "my-221", 1, "DELIVERED", "STALL-VN-02", [
      ["ORIGIN", "Sân bay Nội Bài", 21.2187, 105.8042, -24 * 60, true],
      ["DESTINATION", "Trường đua Randwick", -33.9107, 151.2394, -24 * 59, true],
    ]),
  ],
};

const handover = (id: string, tripId: string, sequence: number, location: string, hours: number, confirmed: boolean, condition: string): CustomerHandover => ({
  id,
  tripId,
  tripSequenceNo: sequence,
  receiverName: confirmed && sequence === 1 && tripId === "my-t1" ? "Đội bốc dỡ Tân Sơn Nhất" : "Nguyễn Văn An",
  receiverPhone: "0912345678",
  handoverLocation: location,
  horseConditionOnArrival: condition,
  photoUrl: tripId === "my-t4" ? PHOTO.cream : null,
  signatureUrl: null,
  handedOverByName: "Võ Khánh Linh",
  handedOverAt: at(hours),
  confirmedByCustomer: confirmed,
  confirmedAt: confirmed ? at(hours + 2) : null,
  rating: tripId === "my-t5" ? 5 : null,
  feedback: null,
});

export const MOCK_MY_HANDOVERS: CustomerHandover[] = [
  handover("my-ho1", "my-t1", 1, "Sân bay Tân Sơn Nhất", -17, true, "Hai ngựa ổn định, đã uống nước."),
  handover("my-ho4", "my-t4", 1, "Trường đua Sóc Sơn", -52, false, "Bạch Mã khỏe mạnh, bước xuống xe bình tĩnh, không trầy xước."),
  handover("my-ho5", "my-t5", 1, "Trường đua Randwick", -24 * 59, true, "Ổn định."),
];

const health = (id: string, horseId: string, hours: number, condition: HorseConditionLog["condition"], note: string): HorseConditionLog => ({
  id,
  horseId,
  horseName: MOCK_MY_HORSES.find((item) => item.id === horseId)!.name,
  stage: hours < -9 ? "PRE_DEPARTURE" : "IN_TRANSIT",
  condition,
  note,
  photoUrls: [],
  recordedByName: "Võ Khánh Linh",
  recordedAt: at(hours),
});

export const MOCK_MY_HEALTH: Record<string, HorseConditionLog[]> = {
  "my-t2": [
    health("my-c1", "my-h1", -3, "STABLE", "Đã bình tĩnh lại, ăn hết phần cỏ khô."),
    health("my-c2", "my-h2", -3, "STABLE", "Uống nước đều, thân nhiệt 37,6°C."),
    health("my-c3", "my-h1", -7, "STRESSED", "Hơi hồi hộp khi máy bay rung, nhân viên đi kèm ở cạnh."),
  ],
};

export const MOCK_MY_NOTIFICATIONS: CustomerNotification[] = [
  { id: "my-n1", type: "STATUS_UPDATE", title: "Chuyến 2 của đơn ORD-2026-0242 đã xuất phát", message: `Chuyến khởi hành lúc ${at(-9)}.`, orderId: "my-242", read: false, createdAt: at(-9) },
  { id: "my-n2", type: "DOC_REQUIRED", title: "Giấy tờ bị từ chối - đơn ORD-2026-0240", message: "Ngựa Storm Dancer - giấy tờ IMPORT_PERMIT: Trang 2 thiếu dấu của trạm kiểm dịch Paris CDG. Vui lòng tải lại giấy tờ.", orderId: "my-240", read: false, createdAt: at(-26) },
  { id: "my-n3", type: "DELIVERED", title: "Đơn ORD-2026-0236 đã được giao", message: "Vui lòng xác nhận biên bản bàn giao.", orderId: "my-236", read: false, createdAt: at(-52) },
  { id: "my-n4", type: "STATUS_UPDATE", title: "Đơn ORD-2026-0240 đã được duyệt", message: "Báo giá 22.800 USD.", orderId: "my-240", read: true, createdAt: at(-100) },
];

export const MOCK_MY_PROFILE: CustomerProfile = {
  id: "my-customer",
  organizationName: "CLB Thiên Mã",
  customerType: "CLUB",
  taxCode: "0309887123",
  address: "Củ Chi, TP. Hồ Chí Minh",
  country: MOCK_COUNTRIES[0],
};
