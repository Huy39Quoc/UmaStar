"use client";

import { ApiError } from "@/api/client";
import { validateUploadFile } from "@/api/files";
import { managerApi } from "@/api/manager";
import {
  MOCK_CHECKLIST,
  MOCK_COSTS,
  MOCK_CUSTOMERS,
  MOCK_HANDOVER,
  MOCK_HORSE_LIST,
  MOCK_INCIDENTS,
  MOCK_COORDINATOR_NOTIFICATIONS,
  MOCK_NOTIFICATIONS,
  MOCK_ON_TIME,
  MOCK_REVENUE,
  MOCK_REVENUE_GROUPS,
  MOCK_ROUTE_CHANGES,
  MOCK_TRACKING,
  MOCK_TRUCK_TRACKING,
  MOCK_USERS,
} from "@/const";
import { MOCK_CITIES, MOCK_COUNTRIES } from "@/const/mock-locations";
import { MOCK_REGULATIONS } from "@/const/mock-regulations";
import { MOCK_VEHICLES } from "@/const/mock-vehicles";
import { APP_CONFIG } from "@/lib/config";
import { everyPage } from "@/lib/utils";
import { useAuthStore } from "@/stores/auth-store";
import { markMockOrderReady, orderService } from "@/services/order.service";
import type { UserProfile, UserStatus } from "@/types/domain";
import type {
  CityInput,
  CityRecord,
  CountryInput,
  CountryRecord,
  DocumentAgency,
  DocumentChecklist,
  DocumentUploadInput,
  LegalDocument,
  PlaceOption,
  RegulationInput,
  TrackingIncident,
  RevenueGroupBy,
  TripTracking,
  IncidentStatus,
  IncidentInput,
  RouteChangeInput,
  StaffUserInput,
} from "@/types/manager";

const mock = APP_CONFIG.useMock;
const MOCK_MANAGER = "Trần Minh Quân";
const actor = () => useAuthStore.getState().user?.fullName ?? MOCK_MANAGER;
const list = <T>(request: () => Promise<T[]>, sample: T[]) =>
  mock ? Promise.resolve(sample.map((item) => ({ ...item }))) : request();

// Bản sao trong bộ nhớ để thao tác ở chế độ mẫu thấy được kết quả.
const users: UserProfile[] = MOCK_USERS.map((item) => ({ ...item }));
const incidents = MOCK_INCIDENTS.map((item) => ({ ...item }));
const routeChanges = MOCK_ROUTE_CHANGES.map((item) => ({ ...item }));
const notifications = MOCK_NOTIFICATIONS.map((item) => ({ ...item }));
const coordinatorNotifications = MOCK_COORDINATOR_NOTIFICATIONS.map((item) => ({ ...item }));
const inbox = () => (useAuthStore.getState().user?.role === "FLEET_COORDINATOR" ? coordinatorNotifications : notifications);
const countries: CountryRecord[] = MOCK_COUNTRIES.map((item) => ({ ...item, nameVi: item.nameVi ?? null }));
const cities: CityRecord[] = MOCK_CITIES.map((item) => ({
  ...item,
  nameVi: item.nameVi ?? null,
  region: item.region ?? null,
  countryName: countries.find((c) => c.id === item.countryId)?.name ?? "",
}));

// Giấy tờ mẫu theo từng đơn, giữ lại để thao tác thẩm định thấy được kết quả.
const checklists = new Map<string, DocumentChecklist["horses"]>();
const remindedAt = new Map<string, number>();

function sampleDocuments(order: Awaited<ReturnType<typeof orderService.get>>): DocumentChecklist["horses"] {
  // Đơn chưa duyệt thì chưa nộp gì, đơn đã qua thẩm định thì đạt hết.
  const force = order.status === "PENDING" ? "MISSING" : order.status === "DOC_PROCESSING" ? null : "APPROVED";
  return order.horses.map((horse) => ({
    horseId: horse.horseId,
    horseName: horse.horseName,
    documents: MOCK_CHECKLIST.horses[0].documents.map((doc): LegalDocument => {
      const base = { ...doc, id: `${order.id}-${horse.horseId}-${doc.id}` };
      if (!force) return base;
      const empty = force === "MISSING";
      return {
        ...base,
        approvalStatus: force,
        rejectReason: null,
        docNumber: empty ? null : (doc.docNumber ?? "HC-2026-001"),
        fileUrl: empty ? null : doc.fileUrl,
        agency: empty ? null : (doc.agency ?? "QUARANTINE_UNIT"),
        agencyRefNo: empty ? null : doc.agencyRefNo,
        uploadedByName: empty ? null : (doc.uploadedByName ?? "Khách nộp"),
        verifiedByName: empty ? null : "Nguyễn Thảo Vy",
      };
    }),
  }));
}

function patchMockDocument(id: string, patch: Partial<LegalDocument>) {
  for (const [orderId, horses] of checklists) {
    const doc = horses.flatMap((horse) => horse.documents).find((item) => item.id === id);
    if (!doc) continue;
    Object.assign(doc, patch);
    if (horses.every((horse) => horse.documents.every((item) => item.approvalStatus === "APPROVED"))) markMockOrderReady(orderId);
    return;
  }
  throw new ApiError({ message: "Không tìm thấy giấy tờ", status: 404, code: 0 });
}

const regulations = MOCK_REGULATIONS.map((item) => ({ ...item }));

function must<T extends { id: string }>(items: T[], id: string): T {
  const found = items.find((item) => item.id === id);
  if (!found) throw new ApiError({ message: "Không tìm thấy dữ liệu", status: 404, code: 0 });
  return found;
}

export const managerService = {
  vehicles: () => list(managerApi.vehicles, MOCK_VEHICLES),
  notifications: () => list(managerApi.notifications, inbox()),
  unreadCount: async () => (mock ? inbox().filter((item) => !item.read).length : (await managerApi.unreadCount()).unreadCount),
  async readNotification(id: string) {
    if (!mock) return void (await managerApi.readNotification(id));
    must(inbox(), id).read = true;
  },
  async readAllNotifications() {
    if (!mock) return void (await managerApi.readAllNotifications());
    inbox().forEach((item) => (item.read = true));
  },
  revenue: (from: string, to: string, groupBy: RevenueGroupBy = "MONTH") =>
    mock ? Promise.resolve({ ...MOCK_REVENUE, groups: MOCK_REVENUE_GROUPS[groupBy] }) : managerApi.revenue(from, to, groupBy),
  costs: (from: string, to: string) => (mock ? Promise.resolve(MOCK_COSTS) : managerApi.costs(from, to)),
  onTime: (from: string, to: string) => (mock ? Promise.resolve(MOCK_ON_TIME) : managerApi.onTime(from, to)),
  incidents: () => list(managerApi.incidents, incidents),
  incident: async (id: string) => (mock ? { ...must(incidents, id) } : managerApi.incident(id)),
  async setIncidentStatus(id: string, status: IncidentStatus, note: string) {
    if (!mock) return void (await managerApi.setIncidentStatus(id, status, note));
    const incident = must(incidents, id);
    // Cùng quy tắc với backend: OPEN → HANDLING → RESOLVED, đóng phải có ghi chú.
    const next = { OPEN: "HANDLING", HANDLING: "RESOLVED", RESOLVED: null }[incident.status];
    if (status !== next || (status === "RESOLVED" && !note)) {
      throw new ApiError({ message: "Không chuyển được trạng thái sự cố", status: 409, code: 0 });
    }
    const resolved = status === "RESOLVED" ? { resolutionNote: note, resolvedByName: actor(), resolvedAt: new Date().toISOString() } : {};
    Object.assign(incident, { status, ...resolved });
  },
  async reportIncident(
    trip: { id: string; orderId: string; orderCode: string; sequenceNo: number },
    input: IncidentInput,
    horseName: string | null,
  ): Promise<string> {
    if (!mock) return (await managerApi.reportIncident(trip.id, input)).id;
    const id = crypto.randomUUID();
    incidents.unshift({
      incidentType: input.incidentType,
      severity: input.severity,
      description: input.description,
      latitude: input.latitude,
      longitude: input.longitude,
      photoUrl: input.photoUrl,
      id,
      orderId: trip.orderId,
      orderCode: trip.orderCode,
      tripSequenceNo: trip.sequenceNo,
      horseName,
      status: "OPEN",
      reportedByName: actor(),
      reportedAt: new Date().toISOString(),
      resolutionNote: null,
      resolvedByName: null,
      resolvedAt: null,
    });
    return id;
  },
  async proposeRouteChange(incidentId: string, input: RouteChangeInput) {
    if (!mock) return void (await managerApi.proposeRouteChange(incidentId, input));
    const incident = must(incidents, incidentId);
    if (incident.status === "RESOLVED") throw new ApiError({ message: "Sự cố đã đóng", status: 409, code: 0 });
    if (Date.parse(input.newEta) <= Date.now()) throw new ApiError({ message: "Giờ đến mới phải ở tương lai", status: 400, code: 0 });
    // Mỗi chuyến chỉ một đề xuất chờ duyệt, như máy chủ.
    const waiting = routeChanges.some(
      (change) =>
        change.status === "PENDING" &&
        change.orderId === incident.orderId &&
        incidents.find((item) => item.id === change.incidentId)?.tripSequenceNo === incident.tripSequenceNo,
    );
    if (waiting) throw new ApiError({ message: "Chuyến này đang có đề xuất chờ duyệt", status: 409, code: 0 });
    routeChanges.unshift({
      ...input,
      id: crypto.randomUUID(),
      orderId: incident.orderId,
      orderCode: incident.orderCode,
      incidentId,
      oldRouteSummary: "Theo kế hoạch hiện tại",
      requestedByName: actor(),
      requestedAt: new Date().toISOString(),
      status: "PENDING",
      decisionNote: null,
      approvedByName: null,
      decidedAt: null,
    });
  },
  routeChanges: (incidentId?: string) =>
    list(
      () => managerApi.routeChanges(incidentId),
      routeChanges.filter((item) => !incidentId || item.incidentId === incidentId),
    ),
  async decideRouteChange(id: string, action: "approve" | "reject", note: string) {
    if (!mock) return void (await managerApi.decideRouteChange(id, action, note));
    Object.assign(must(routeChanges, id), {
      status: action === "approve" ? "APPROVED" : "REJECTED",
      decisionNote: note || null,
      approvedByName: MOCK_MANAGER,
      decidedAt: new Date().toISOString(),
    });
  },
  users: () => list(managerApi.users, users),
  async createUser(input: StaffUserInput) {
    if (!mock) return void (await managerApi.createUser(input));
    users.push({
      id: `user-${users.length + 1}`,
      fullName: input.fullName,
      email: input.email,
      phone: input.phone ?? null,
      role: input.role,
      status: "ACTIVE",
      emailVerified: false,
      lastLoginAt: null,
      createdAt: new Date().toISOString(),
    });
  },
  async setUserStatus(id: string, status: UserStatus) {
    if (!mock) return void (await managerApi.setUserStatus(id, status));
    must(users, id).status = status;
  },
  customers: () => list(managerApi.customers, MOCK_CUSTOMERS),
  horses: () => list(managerApi.horses, MOCK_HORSE_LIST),
  countries: () => list(managerApi.countries, countries),
  async saveCountry(id: string | null, input: CountryInput) {
    if (!mock) return void (await managerApi.saveCountry(id, input));
    if (id) Object.assign(must(countries, id), input);
    else countries.push({ id: `country-${countries.length + 1}`, ...input });
  },
  cities: () => list(managerApi.cities, cities),
  async saveCity(id: string | null, input: CityInput) {
    if (!mock) return void (await managerApi.saveCity(id, input));
    const countryName = countries.find((c) => c.id === input.countryId)?.name ?? "";
    if (id) Object.assign(must(cities, id), input, { countryName });
    else cities.push({ id: `city-${cities.length + 1}`, countryName, ...input });
  },
  async documents(orderId: string): Promise<DocumentChecklist> {
    if (!mock) return managerApi.documents(orderId);
    const order = await orderService.get(orderId);
    if (!checklists.has(orderId)) checklists.set(orderId, sampleDocuments(order));
    const horses = checklists.get(orderId)!.map((horse) => ({ ...horse, documents: horse.documents.map((doc) => ({ ...doc })) }));
    const all = horses.flatMap((horse) => horse.documents);
    const count = (status: string) => all.filter((doc) => doc.approvalStatus === status).length;
    return {
      orderId,
      orderCode: order.orderCode,
      orderStatus: order.status,
      totalCount: all.length,
      approvedCount: count("APPROVED"),
      missingCount: count("MISSING"),
      rejectedCount: count("REJECTED"),
      horses,
    };
  },
  async uploadDocument(id: string, input: DocumentUploadInput) {
    const invalid = validateUploadFile(input.file, "DOCUMENT");
    if (invalid) throw new ApiError({ message: invalid, status: 400, code: 0 });
    if (!mock) return void (await managerApi.uploadDocument(id, input));
    patchMockDocument(id, {
      approvalStatus: "SUBMITTED",
      docNumber: input.docNumber,
      docTypeOther: input.docTypeOther ?? null,
      submittedAt: new Date().toISOString(),
      approvedAt: null,
      fileUrl: URL.createObjectURL(input.file),
      issueDate: input.issueDate ?? null,
      expiryDate: input.expiryDate ?? null,
      uploadedByName: "Nguyễn Thảo Vy",
      agency: null,
      agencyRefNo: null,
      rejectReason: null,
      verifiedByName: null,
    });
  },
  async submitDocument(id: string, agency: DocumentAgency, agencyRefNo: string) {
    if (!mock) return void (await managerApi.submitDocument(id, agency, agencyRefNo));
    patchMockDocument(id, { approvalStatus: "UNDER_REVIEW", agency, agencyRefNo });
  },
  /** `rejectReason` null là duyệt đạt. */
  async reviewDocument(id: string, rejectReason: string | null) {
    if (!mock) return void (await managerApi.reviewDocument(id, rejectReason));
    patchMockDocument(id, {
      approvalStatus: rejectReason ? "REJECTED" : "APPROVED",
      rejectReason,
      verifiedByName: "Nguyễn Thảo Vy",
      approvedAt: rejectReason ? null : new Date().toISOString(),
    });
  },
  async remindDocuments(orderId: string) {
    if (!mock) return void (await managerApi.remindDocuments(orderId));
    if (Date.now() - (remindedAt.get(orderId) ?? 0) < 86_400_000) {
      throw new ApiError({ message: "Đơn này đã được nhắc trong 24 giờ qua", status: 429, code: 0 });
    }
    remindedAt.set(orderId, Date.now());
  },
  /** Đơn còn hiệu lực kèm danh mục giấy tờ. */
  // shortcut: API đơn không kèm người phụ trách và tiến độ giấy tờ nên gọi thêm 2 yêu cầu mỗi đơn, cần API tổng hợp khi chậm.
  async orderDocuments() {
    const orders = await everyPage((page) => orderService.search({ page, size: 100 }));
    return Promise.all(
      orders
        .filter((item) => item.status !== "REJECTED" && item.status !== "CANCELLED")
        .map(async (item) => {
          const [order, docs] = await Promise.all([orderService.get(item.id), managerService.documents(item.id)]);
          return { order, docs };
        }),
    );
  },
  regulations: (countryId: string) =>
    list(
      () => managerApi.regulations(countryId),
      regulations.filter((item) => item.countryId === countryId && item.active),
    ),
  allRegulations: () => (mock ? Promise.resolve(regulations.map((item) => ({ ...item }))) : managerApi.allRegulations()),
  async saveRegulation(id: string | null, input: RegulationInput) {
    if (!mock) return void (await managerApi.saveRegulation(id, input));
    const country = countries.find((c) => c.id === input.countryId);
    const patch = {
      ...input,
      countryName: country?.name ?? "",
      countryIsoCode: country?.isoCode ?? "",
      cityName: cities.find((c) => c.id === input.cityId)?.name ?? null,
      updatedByName: "Nguyễn Thảo Vy",
      updatedAt: new Date().toISOString(),
    };
    if (id) Object.assign(must(regulations, id), patch);
    else regulations.unshift({ id: `regulation-${regulations.length + 1}`, updatedById: null, createdAt: patch.updatedAt, ...patch });
  },
  async deactivateRegulation(id: string) {
    if (!mock) return void (await managerApi.deactivateRegulation(id));
    must(regulations, id).active = false;
  },
  placeCountries: (): Promise<PlaceOption[]> => (mock ? Promise.resolve(countries.filter((c) => c.active)) : managerApi.placeCountries()),
  placeCities: (countryId: string): Promise<PlaceOption[]> =>
    mock ? Promise.resolve(cities.filter((c) => c.countryId === countryId && c.active)) : managerApi.placeCities(countryId),
  async tracking(orderId: string): Promise<TripTracking[]> {
    if (!mock) return (await managerApi.tracking(orderId)).trips;
    const trips = orderId === "ord-0141" ? MOCK_TRUCK_TRACKING : MOCK_TRACKING;
    // Đơn mẫu đã giao thì mọi chuyến đều đã tới đích.
    if (!["DELIVERED", "COMPLETED"].includes((await orderService.get(orderId)).status)) return trips;
    return trips.map((trip) => ({
      ...trip,
      status: "DELIVERED",
      actualStart: trip.actualStart ?? trip.plannedStart,
      actualEnd: trip.actualEnd ?? trip.plannedEnd,
      currentLat: null,
      currentLng: null,
      stops: trip.stops.map((stop) => ({ ...stop, status: "ARRIVED", actualArrival: stop.actualArrival ?? stop.plannedArrival })),
    }));
  },
  /** Sự cố đang mở của đơn. Chuyên viên không gọi được API sự cố nên lấy từ dữ liệu theo dõi. */
  openIncidents: async (orderId: string, trips: TripTracking[]): Promise<TrackingIncident[]> =>
    mock ? incidents.filter((item) => item.orderId === orderId && item.status !== "RESOLVED") : trips.flatMap((trip) => trip.openIncidents ?? []),
  handover: (tripId: string) => (mock ? Promise.resolve(MOCK_HANDOVER) : managerApi.handover(tripId)),
  async setFinalCost(orderId: string, actualCost: number) {
    if (!mock) await managerApi.setFinalCost(orderId, actualCost);
  },
};
