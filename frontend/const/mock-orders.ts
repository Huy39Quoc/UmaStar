import type {
  ApprovalStatus,
  DocType,
  OrderStatus,
  TripStatus,
} from "@/types/domain";

export interface MockHorse {
  id: string;
  name: string;
  microchipNo: string;
  breed: string;
  weightKg: number;
  stallNumber: string;
}

export interface MockOrder {
  id: string;
  orderCode: string;
  customerName: string;
  transportType: "DOMESTIC" | "INTERNATIONAL";
  originLabel: string;
  destinationLabel: string;
  requestedDeparture: string;
  requestedArrival: string;
  horseCount: number;
  quotedPrice: number;
  currency: string;
  status: OrderStatus;
}

export interface MockDocumentChecklistItem {
  id: string;
  orderCode: string;
  horseId: string;
  horseName: string;
  docType: DocType;
  approvalStatus: ApprovalStatus;
  expiryDate: string | null;
}

export interface MockTripStop {
  id: string;
  sequenceNo: number;
  stopType: "ORIGIN" | "REST_STOP" | "CUSTOMS" | "DESTINATION";
  title: string;
  plannedArrival: string;
  status: "PENDING" | "ARRIVED" | "COMPLETED";
}

export interface MockTrip {
  id: string;
  tripCode: string;
  orderCode: string;
  routeLabel: string;
  vehicleCode: string;
  driverName: string;
  escortName: string;
  status: TripStatus;
  lastReportedMilestone: string;
  lastUpdatedAt: string;
  stops: MockTripStop[];
}

/** Dữ liệu mẫu Ngựa đua, Đơn hàng, Hồ sơ & Chuyến đi (Prototype / Mock cho UI v3). */
export const MOCK_HORSES: MockHorse[] = [
  {
    id: "horse-01",
    name: "Midnight Sovereign",
    microchipNo: "985112004819201",
    breed: "Thoroughbred",
    weightKg: 492,
    stallNumber: "A-01",
  },
  {
    id: "horse-02",
    name: "Champagne Comet",
    microchipNo: "985112004819202",
    breed: "Thoroughbred",
    weightKg: 478,
    stallNumber: "A-02",
  },
  {
    id: "horse-03",
    name: "Saigon Tempest",
    microchipNo: "985112004819203",
    breed: "Arabian",
    weightKg: 445,
    stallNumber: "B-01",
  },
];

export const MOCK_ORDERS: MockOrder[] = [
  {
    id: "ord-01",
    orderCode: "ORD-2026-0142",
    customerName: "CLB Thiên Mã",
    transportType: "INTERNATIONAL",
    originLabel: "TP. Hồ Chí Minh (VN)",
    destinationLabel: "Dubai (AE)",
    requestedDeparture: "2026-12-06T04:00:00Z",
    requestedArrival: "2026-12-07T16:00:00Z",
    horseCount: 2,
    quotedPrice: 19600,
    currency: "USD",
    status: "IN_TRANSIT",
  },
  {
    id: "ord-02",
    orderCode: "ORD-2026-0143",
    customerName: "Trường đua Lam Sơn",
    transportType: "INTERNATIONAL",
    originLabel: "Paris (FR)",
    destinationLabel: "Dubai (AE)",
    requestedDeparture: "2026-12-12T06:00:00Z",
    requestedArrival: "2026-12-13T18:00:00Z",
    horseCount: 3,
    quotedPrice: 25350,
    currency: "USD",
    status: "DOC_PROCESSING",
  },
  {
    id: "ord-03",
    orderCode: "ORD-2026-0144",
    customerName: "Nguyễn Văn An",
    transportType: "DOMESTIC",
    originLabel: "TP. Hồ Chí Minh (VN)",
    destinationLabel: "Hà Nội (VN)",
    requestedDeparture: "2026-12-18T02:00:00Z",
    requestedArrival: "2026-12-19T14:00:00Z",
    horseCount: 1,
    quotedPrice: 4200,
    currency: "USD",
    status: "PENDING",
  },
];

export const MOCK_DOCUMENT_CHECKLIST: MockDocumentChecklistItem[] = [
  {
    id: "doc-01",
    orderCode: "ORD-2026-0143",
    horseId: "horse-01",
    horseName: "Midnight Sovereign",
    docType: "HORSE_PASSPORT",
    approvalStatus: "APPROVED",
    expiryDate: "2028-05-20",
  },
  {
    id: "doc-02",
    orderCode: "ORD-2026-0143",
    horseId: "horse-01",
    horseName: "Midnight Sovereign",
    docType: "VACCINATION_CERT",
    approvalStatus: "UNDER_REVIEW",
    expiryDate: "2027-03-15",
  },
  {
    id: "doc-03",
    orderCode: "ORD-2026-0143",
    horseId: "horse-02",
    horseName: "Champagne Comet",
    docType: "IMPORT_PERMIT",
    approvalStatus: "MISSING",
    expiryDate: null,
  },
];

export const MOCK_TRIPS: MockTrip[] = [
  {
    id: "trip-01",
    tripCode: "TRP-2026-0089",
    orderCode: "ORD-2026-0142",
    routeLabel: "TP. Hồ Chí Minh → Dubai",
    vehicleCode: "51D-882.41 · STALL-EK-09A",
    driverName: "Phạm Quốc Bảo",
    escortName: "Võ Khánh Linh",
    status: "IN_TRANSIT",
    lastReportedMilestone: "Đã thông quan kiểm dịch xuất cảnh tại SGN",
    lastUpdatedAt: "2026-12-01T11:20:00Z",
    stops: [
      {
        id: "stop-01",
        sequenceNo: 1,
        stopType: "ORIGIN",
        title: "Chuồng nuôi Củ Chi — TP.HCM",
        plannedArrival: "2026-12-01T04:00:00Z",
        status: "COMPLETED",
      },
      {
        id: "stop-02",
        sequenceNo: 2,
        stopType: "CUSTOMS",
        title: "Cửa khẩu Hàng hóa Tân Sơn Nhất",
        plannedArrival: "2026-12-01T07:30:00Z",
        status: "COMPLETED",
      },
      {
        id: "stop-03",
        sequenceNo: 3,
        stopType: "REST_STOP",
        title: "Trạm trung chuyển Doha / DXB",
        plannedArrival: "2026-12-01T18:00:00Z",
        status: "ARRIVED",
      },
      {
        id: "stop-04",
        sequenceNo: 4,
        stopType: "DESTINATION",
        title: "Meydan Quarantine & Stables — Dubai",
        plannedArrival: "2026-12-02T02:00:00Z",
        status: "PENDING",
      },
    ],
  },
];
