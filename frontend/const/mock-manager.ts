import type {
  Customer,
  CostReport,
  DocumentChecklist,
  Handover,
  Horse,
  Incident,
  Notification,
  OnTimeReport,
  RevenueGroupBy,
  RevenueReport,
  RouteChange,
  TripTracking,
} from "@/types/manager";

/** Dữ liệu mẫu cho các màn Quản lý khi NEXT_PUBLIC_USE_MOCK=true. */
export const MOCK_NOTIFICATIONS: Notification[] = [
  { id: "n1", title: "Đơn mới chờ duyệt", message: "CLB Hoàng Gia gửi đơn ORD-2026-0144.", orderId: "ord-0144", read: false, createdAt: "2026-12-03T12:45:00Z" },
  { id: "n2", title: "Đề xuất đổi lộ trình", message: "Điều phối đề xuất hạ cánh tại Phnom Pênh cho ORD-2026-0142.", orderId: "ord-0142", read: false, createdAt: "2026-12-06T03:15:00Z" },
  { id: "n3", title: "Sự cố khẩn cấp", message: "Thời tiết xấu trên chuyến của ORD-2026-0142.", orderId: "ord-0142", read: false, createdAt: "2026-12-06T03:05:00Z" },
  { id: "n4", title: "Đơn mới chờ duyệt", message: "CLB Phương Nam gửi đơn ORD-2026-0145.", orderId: "ord-0145", read: false, createdAt: "2026-12-04T02:00:00Z" },
];

/** Thông báo điều phối viên nhận được, theo các sự kiện máy chủ gửi cho vai trò này. */
export const MOCK_COORDINATOR_NOTIFICATIONS: Notification[] = [
  { id: "nc1", title: "Bạn được phân công điều phối đơn ORD-2026-0140", message: "CLB Thiên Mã · Hà Nội → Paris.", orderId: "ord-0140", read: false, createdAt: "2026-12-08T02:00:00Z" },
  { id: "nc2", title: "Sự cố khẩn cấp", message: "Thời tiết xấu trên chuyến 2 của ORD-2026-0142.", orderId: "ord-0142", read: false, createdAt: "2026-12-06T03:05:00Z" },
  { id: "nc3", title: "Bạn được phân công điều phối đơn ORD-2026-0143", message: "Trường đua Lam Sơn · Paris → Dubai.", orderId: "ord-0143", read: true, createdAt: "2026-12-02T04:00:00Z" },
];

export const MOCK_INCIDENTS: Incident[] = [
  { id: "inc-019", orderId: "ord-0142", orderCode: "ORD-2026-0142", tripSequenceNo: 2, horseName: null, incidentType: "BAD_WEATHER", severity: "CRITICAL", status: "HANDLING", description: "Thời tiết xấu trên vịnh Thái Lan. Điều phối đề xuất hạ cánh kỹ thuật tại Phnom Pênh.", photoUrl: "/images/sample-storm.svg", reportedByName: "Võ Khánh Linh", reportedAt: "2026-12-06T03:05:00Z", resolutionNote: null, resolvedByName: null, resolvedAt: null, latitude: 10.2, longitude: 102.4 },
  { id: "inc-020", orderId: "ord-0142", orderCode: "ORD-2026-0142", tripSequenceNo: 2, horseName: "Midnight Sovereign", incidentType: "HORSE_MEDICAL", severity: "MEDIUM", status: "OPEN", description: "Ngựa bồn chồn khi máy bay rung, cần theo dõi thêm.", photoUrl: null, reportedByName: "Võ Khánh Linh", reportedAt: "2026-12-06T02:40:00Z", resolutionNote: null, resolvedByName: null, resolvedAt: null, latitude: null, longitude: null },
  { id: "inc-018", orderId: "ord-0141", orderCode: "ORD-2026-0141", tripSequenceNo: 1, horseName: "Bạch Mã", incidentType: "HORSE_MEDICAL", severity: "MEDIUM", status: "OPEN", description: "Ngựa bỏ ăn, đã báo điều phối.", photoUrl: null, reportedByName: "Võ Khánh Linh", reportedAt: "2026-12-09T01:30:00Z", resolutionNote: null, resolvedByName: null, resolvedAt: null, latitude: null, longitude: null },
  { id: "inc-015", orderId: "ord-0139", orderCode: "ORD-2026-0139", tripSequenceNo: 1, horseName: null, incidentType: "BORDER_CONGESTION", severity: "LOW", status: "RESOLVED", description: "Tắc nghẽn cửa khẩu, đã đổi giờ tiếp nhận.", photoUrl: null, reportedByName: "Phạm Quốc Bảo", reportedAt: "2026-11-26T09:40:00Z", resolutionNote: "Đã đổi giờ tiếp nhận.", resolvedByName: "Lê Hoàng Nam", resolvedAt: "2026-11-26T12:10:00Z", latitude: null, longitude: null },
];

export const MOCK_ROUTE_CHANGES: RouteChange[] = [
  { id: "rc-1", orderId: "ord-0142", orderCode: "ORD-2026-0142", incidentId: "inc-019", reason: "Thời tiết xấu trên vịnh Thái Lan", oldRouteSummary: "Bay thẳng đến Dubai (dự kiến kết thúc 2026-12-07T09:00:00Z)", newRouteSummary: "Hạ cánh kỹ thuật tại Phnom Pênh", extraCost: 1850, newEta: "2026-12-07T13:30:00Z", requestedByName: "Lê Hoàng Nam", requestedAt: "2026-12-06T03:15:00Z", status: "PENDING", decisionNote: null, approvedByName: null, decidedAt: null },
  { id: "rc-0", orderId: "ord-0142", orderCode: "ORD-2026-0142", incidentId: "inc-019", reason: "Tránh vùng mưa dông", oldRouteSummary: "Bay thẳng đến Dubai (dự kiến kết thúc 2026-12-07T09:00:00Z)", newRouteSummary: "Bay vòng qua Kuala Lumpur", extraCost: 3200, newEta: "2026-12-07T16:00:00Z", requestedByName: "Lê Hoàng Nam", requestedAt: "2026-12-06T03:08:00Z", status: "REJECTED", decisionNote: "Chi phí quá cao, tìm điểm hạ cánh gần hơn.", approvedByName: "Trần Minh Quân", decidedAt: "2026-12-06T03:12:00Z" },
];

export const MOCK_CUSTOMERS: Customer[] = [
  { id: "c0", taxCode: "0314928172", country: { name: "Việt Nam", isoCode: "VN" }, fullName: "Nguyễn Minh Khôi", email: "royal.club@umastar.local", phone: "+84 28 3822 9911", organizationName: "CLB Hoàng Gia", customerType: "CLUB", address: "Sóc Sơn, Hà Nội" },
  { id: "c1", taxCode: "0309887123", country: { name: "Việt Nam", isoCode: "VN" }, fullName: "Nguyễn Minh Khôi", email: "customer@umastar.local", phone: "0901112233", organizationName: "CLB Đua Ngựa Hoàng Gia", customerType: "CLUB", address: "Quận 12, TP. Hồ Chí Minh" },
];

export const MOCK_HORSE_LIST: Horse[] = [
  { id: "h5", ownerName: "Trường đua Lam Sơn", name: "Storm Dancer", microchipNo: "985112004819209", breed: "Thoroughbred", sex: "STALLION", weightKg: 485, passportNo: "FEI-FR-2025-881", birthDate: "2021-04-14", color: "Nâu đỏ", healthNotes: "Đã tiêm phòng cúm ngựa và uốn ván đầy đủ. Nhạy cảm với tiếng ồn lớn khi lên xe." },
  { id: "h6", ownerName: "Trường đua Lam Sơn", name: "Desert Mirage", microchipNo: "985112004819215", breed: "Thoroughbred", sex: "MARE", weightKg: 472, passportNo: "FEI-FR-2024-512", birthDate: "2020-03-02", color: "Xám", healthNotes: "Cần cho uống nước định kỳ trên chặng dài." },
  { id: "h3", ownerName: "CLB Hoàng Gia", name: "Champagne Comet", microchipNo: "985112004819202", breed: "Thoroughbred", sex: "STALLION", weightKg: 478, passportNo: "FEI-VN-2024-207", birthDate: "2020-08-19", color: "Vàng nhạt", healthNotes: "Thể trạng ổn định, đã quen thùng vận chuyển hàng không." },
  { id: "h1", ownerName: "CLB Hoàng Gia", name: "Midnight Sovereign", microchipNo: "985112004819201", breed: "Thoroughbred", sex: "STALLION", weightKg: 492, passportNo: "FEI-VN-2023-118", birthDate: "2019-05-07", color: "Đen", healthNotes: "Nhạy cảm với tiếng ồn động cơ, kiểm tra thân nhiệt trước khi lên khoang." },
];

export const MOCK_REVENUE: RevenueReport = {
  groups: [
    ...["07", "08", "09", "10", "11", "12"].map((month, i) => ({ key: `2026-${month}`, label: `Tháng ${month}`, currency: "USD", orderCount: i + 2, totalRevenue: 16000 + i * 3000 })),
    { key: "2026-10", label: "Tháng 10", currency: "VND", orderCount: 2, totalRevenue: 84000000 },
    { key: "2026-11", label: "Tháng 11", currency: "VND", orderCount: 3, totalRevenue: 102000000 },
  ],
  totals: [
    { currency: "USD", orderCount: 27, totalRevenue: 141000 },
    { currency: "VND", orderCount: 5, totalRevenue: 186000000 },
  ],
};

export const MOCK_REVENUE_GROUPS: Record<RevenueGroupBy, RevenueReport["groups"]> = {
  MONTH: MOCK_REVENUE.groups,
  CUSTOMER: [
    { key: "c1", label: "CLB Thiên Mã", currency: "USD", orderCount: 12, totalRevenue: 68000 },
    { key: "c2", label: "CLB Hoàng Gia", currency: "USD", orderCount: 9, totalRevenue: 45000 },
    { key: "c3", label: "CLB Phương Nam", currency: "USD", orderCount: 6, totalRevenue: 28000 },
    { key: "c4", label: "Chủ ngựa Minh Tâm", currency: "VND", orderCount: 5, totalRevenue: 186000000 },
  ],
  TRANSPORT_TYPE: [
    { key: "INTERNATIONAL", label: "INTERNATIONAL", currency: "USD", orderCount: 27, totalRevenue: 141000 },
    { key: "DOMESTIC", label: "DOMESTIC", currency: "VND", orderCount: 5, totalRevenue: 186000000 },
  ],
};

export const MOCK_COSTS: CostReport = {
  summaries: [
    { currency: "USD", orderCount: 27, ordersWithActualCost: 27, totalQuotedPrice: 141000, totalActualCost: 96424, variance: -44576, totalApprovedExtraCost: 1850 },
    { currency: "VND", orderCount: 5, ordersWithActualCost: 4, totalQuotedPrice: 150000000, totalActualCost: 112000000, variance: -38000000, totalApprovedExtraCost: 0 },
  ],
  topOverruns: [{ orderId: "ord-0142", orderCode: "ORD-2026-0142", currency: "USD", quotedPrice: 19600, actualCost: 21450, variance: 1850, approvedExtraCost: 1850 }],
};

export const MOCK_ON_TIME: OnTimeReport = {
  toleranceMinutes: 30,
  deliveredTrips: 37,
  scheduledTrips: 36,
  onTimeTrips: 34,
  lateTrips: 2,
  onTimeRatePercent: 94.4,
  averageDelayMinutes: 48,
  maxDelayMinutes: 65,
  byTransportType: [
    { transportType: "INTERNATIONAL", scheduledTrips: 22, onTimeTrips: 20, lateTrips: 2, onTimeRatePercent: 90.9 },
    { transportType: "DOMESTIC", scheduledTrips: 14, onTimeTrips: 14, lateTrips: 0, onTimeRatePercent: 100 },
  ],
};

export const MOCK_CHECKLIST: Omit<DocumentChecklist, "orderId" | "orderCode" | "orderStatus"> = {
  totalCount: 4,
  approvedCount: 2,
  missingCount: 1,
  rejectedCount: 1,
  horses: [
    {
      horseId: "h2",
      horseName: "Storm Dancer",
      documents: [
        { id: "d1", docType: "HORSE_PASSPORT", approvalStatus: "APPROVED", docNumber: "FEI-FR-2025-881", fileUrl: "/files/passport_storm.pdf", issueDate: "2025-01-12", expiryDate: "2028-01-12", rejectReason: null, agency: "MINISTRY_OF_AGRICULTURE", agencyRefNo: "MOA-9042", uploadedByName: "Khách nộp", verifiedByName: "Thảo Vy", submittedAt: "2026-12-01T07:20:00Z", approvedAt: "2026-12-02T03:05:00Z" },
        { id: "d2", docType: "VACCINATION_CERT", approvalStatus: "UNDER_REVIEW", docNumber: "VAC-2026-310", fileUrl: "/files/vaccine_storm.pdf", issueDate: "2026-10-05", expiryDate: "2027-10-05", rejectReason: null, agency: "QUARANTINE_UNIT", agencyRefNo: "QU-4418", uploadedByName: "Thảo Vy", verifiedByName: null, submittedAt: "2026-12-02T02:10:00Z" },
        { id: "d3", docType: "HEALTH_CERT", approvalStatus: "SUBMITTED", docNumber: "HC-FR-2026-119", fileUrl: "/files/health_storm.pdf", issueDate: "2026-12-01", expiryDate: "2026-12-25", rejectReason: null, agency: null, agencyRefNo: null, uploadedByName: "Khách nộp", verifiedByName: null, submittedAt: "2026-12-03T04:45:00Z" },
        { id: "d4", docType: "IMPORT_PERMIT", approvalStatus: "REJECTED", docNumber: "IMP-AE-2026-09", fileUrl: "/files/import_dxb_v1.pdf", issueDate: null, expiryDate: null, rejectReason: "Thiếu dấu trạm DXB", agency: "QUARANTINE_UNIT", agencyRefNo: "DXB-ERR-09", uploadedByName: "Khách nộp", verifiedByName: "Thảo Vy", submittedAt: "2026-12-01T07:35:00Z" },
      ],
    },
  ],
};

type RawStop = Omit<TripTracking["stops"][number], "status">;
type RawTrip = Omit<TripTracking, "stops" | "statusLogs" | "path"> & Partial<Pick<TripTracking, "path">> & { stops: RawStop[] };

/** Suy trạng thái điểm dừng và nhật ký mốc từ giờ đến thực tế, để dữ liệu mẫu luôn khớp nhau. */
function track(trips: RawTrip[]): TripTracking[] {
  return trips.map((trip) => ({
    path: [],
    plannedStart: trip.stops[0].plannedArrival,
    actualStart: trip.stops[0].actualArrival,
    plannedEnd: trip.stops[trip.stops.length - 1].plannedArrival,
    actualEnd: trip.stops[trip.stops.length - 1].actualArrival,
    ...trip,
    stops: trip.stops.map((stop, index) => ({
      stopType: index === 0 ? "ORIGIN" : index === trip.stops.length - 1 ? "DESTINATION" : stop.locationName.includes("kiểm dịch") ? "CUSTOMS" : stop.locationName.includes("quá cảnh") ? "TRANSIT" : "REST",
      ...stop, status: !stop.actualArrival ? "PENDING" : stop.locationName.includes("kiểm dịch") ? "CLEARED" : "ARRIVED",
    })),
    statusLogs: trip.stops.flatMap((stop, index) =>
      stop.actualArrival
        ? [
            {
              id: `log-${stop.id}`,
              stopId: stop.id,
              manual: false,
              photoUrl: null,
              stopLocationName: stop.locationName,
              status: index === 0 ? "DEPARTED" : index === trip.stops.length - 1 ? "DELIVERED" : "ARRIVED_STOP",
              reportedByName: "Võ Khánh Linh",
              reportedAt: stop.actualArrival,
              note: null,
            } as const,
            ...(stop.locationName.includes("kiểm dịch")
              ? [
                  {
                    id: `cleared-${stop.id}`,
                    stopId: stop.id,
                    manual: true,
                    photoUrl: "/images/app-backdrop.jpg",
                    stopLocationName: stop.locationName,
                    status: "CUSTOMS_CLEARED",
                    reportedByName: "Lê Hoàng Nam",
                    reportedAt: new Date(Date.parse(stop.actualArrival) + 5_400_000).toISOString(),
                    note: "Hồ sơ hợp lệ, không giữ lại ngựa nào.",
                  } as const,
                ]
              : []),
          ]
        : [],
    ),
  }));
}

/** Chuyến đi xe tải của đơn nội địa ord-0141, để thấy đường bám theo đường bộ. */
export const MOCK_TRUCK_TRACKING: TripTracking[] = track([
  {
    tripId: "trip-090",
    sequenceNo: 1,
    status: "PLANNED",
    vehicleCodeOrPlate: "51D-882.41",
    currentLat: null,
    currentLng: null,
    lastLocationAt: null,
    stops: [
      { id: "t1", sequenceNo: 1, locationName: "Trại ngựa Củ Chi", latitude: 10.9733, longitude: 106.4933, plannedArrival: "2026-12-09T01:00:00Z", actualArrival: null },
      { id: "t2", sequenceNo: 2, locationName: "Trạm nghỉ Đà Nẵng", latitude: 16.0544, longitude: 108.2022, plannedArrival: "2026-12-09T18:00:00Z", actualArrival: null },
      { id: "t3", sequenceNo: 3, locationName: "Trung tâm đua ngựa Sóc Sơn", latitude: 21.2571, longitude: 105.8486, plannedArrival: "2026-12-10T10:00:00Z", actualArrival: null },
    ],
  },
]);

/** Đơn đi Dubai: xe tải ra sân bay, máy bay quá cảnh Bangkok, xe tải về trường đua. */
export const MOCK_TRACKING: TripTracking[] = track([
  {
    tripId: "trip-087",
    sequenceNo: 1,
    status: "DELIVERED",
    vehicleCodeOrPlate: "29H-409.12",
    currentLat: null,
    currentLng: null,
    lastLocationAt: null,
    stops: [
      { id: "s1", sequenceNo: 1, locationName: "Trại ngựa Củ Chi", latitude: 10.9733, longitude: 106.4933, plannedArrival: "2026-12-05T13:00:00Z", actualArrival: "2026-12-05T13:00:00Z" },
      { id: "s2", sequenceNo: 2, locationName: "Khu cách ly kiểm dịch Thủ Đức", latitude: 10.8494, longitude: 106.7537, plannedArrival: "2026-12-05T15:00:00Z", actualArrival: "2026-12-05T15:10:00Z" },
      { id: "s3", sequenceNo: 3, locationName: "Sân bay Tân Sơn Nhất", latitude: 10.8125, longitude: 106.665, plannedArrival: "2026-12-05T21:00:00Z", actualArrival: "2026-12-05T21:05:00Z" },
    ],
  },
  {
    tripId: "trip-088",
    sequenceNo: 2,
    status: "IN_TRANSIT",
    vehicleCodeOrPlate: "STALL-EK-09A",
    currentLat: 12.96,
    currentLng: 103.7,
    lastLocationAt: "2026-12-06T07:20:00Z",
    path: [
      { latitude: 10.8125, longitude: 106.665 },
      { latitude: 11.75, longitude: 105.8 },
      { latitude: 12.45, longitude: 104.8 },
      { latitude: 12.96, longitude: 103.7 },
    ],
    stops: [
      { id: "s4", sequenceNo: 1, locationName: "Sân bay Tân Sơn Nhất", latitude: 10.8125, longitude: 106.665, plannedArrival: "2026-12-06T04:00:00Z", actualArrival: "2026-12-06T04:05:00Z" },
      { id: "s5", sequenceNo: 2, locationName: "Sân bay Suvarnabhumi, Bangkok (quá cảnh)", latitude: 13.69, longitude: 100.7501, plannedArrival: "2026-12-06T08:30:00Z", actualArrival: null },
      { id: "s6", sequenceNo: 3, locationName: "Sân bay Al Maktoum, Dubai", latitude: 24.8964, longitude: 55.1614, plannedArrival: "2026-12-07T09:00:00Z", actualArrival: null },
    ],
  },
  {
    tripId: "trip-089",
    sequenceNo: 3,
    status: "PLANNED",
    vehicleCodeOrPlate: "DXB-48213",
    currentLat: null,
    currentLng: null,
    lastLocationAt: null,
    stops: [
      { id: "s7", sequenceNo: 1, locationName: "Sân bay Al Maktoum, Dubai", latitude: 24.8964, longitude: 55.1614, plannedArrival: "2026-12-07T11:00:00Z", actualArrival: null },
      { id: "s8", sequenceNo: 2, locationName: "Trạm kiểm dịch nhập cảnh Dubai", latitude: 25.0512, longitude: 55.2301, plannedArrival: "2026-12-07T12:30:00Z", actualArrival: null },
      { id: "s9", sequenceNo: 3, locationName: "Trường đua Meydan", latitude: 25.1575, longitude: 55.3035, plannedArrival: "2026-12-07T16:00:00Z", actualArrival: null },
    ],
  },
]);

export const MOCK_HANDOVER: Handover = {
  receiverName: "Nguyễn Văn An",
  receiverPhone: "0912345678",
  handoverLocation: "Trại ngựa Củ Chi",
  horseConditionOnArrival: "Ổn định, không xây xát.",
  photoUrl: null,
  signatureUrl: null,
  handedOverByName: "Võ Khánh Linh",
  handedOverAt: "2026-11-27T08:18:00Z",
  confirmedByCustomer: true,
  confirmedAt: "2026-11-27T10:05:00Z",
  rating: 5,
  feedback: "Ngựa về trại rất khỏe.",
};
