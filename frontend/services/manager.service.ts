"use client";

import { ApiError } from "@/api/client";
import { managerApi } from "@/api/manager";
import {
  MOCK_CHECKLIST,
  MOCK_COSTS,
  MOCK_CUSTOMERS,
  MOCK_HANDOVER,
  MOCK_HORSE_LIST,
  MOCK_INCIDENTS,
  MOCK_NOTIFICATIONS,
  MOCK_ON_TIME,
  MOCK_REVENUE,
  MOCK_ROUTE_CHANGES,
  MOCK_TRACKING,
  MOCK_TRUCK_TRACKING,
  MOCK_USERS,
} from "@/const";
import { MOCK_CITIES, MOCK_COUNTRIES } from "@/const/mock-locations";
import { MOCK_REGULATIONS } from "@/const/mock-regulations";
import { MOCK_VEHICLES } from "@/const/mock-vehicles";
import { APP_CONFIG } from "@/lib/config";
import { orderService } from "@/services/order.service";
import type { PageResponse } from "@/types/api";
import type { UserProfile, UserStatus } from "@/types/domain";
import type {
  CityInput,
  CityRecord,
  CountryInput,
  CountryRecord,
  DocumentChecklist,
  IncidentStatus,
  StaffUserInput,
} from "@/types/manager";

const mock = APP_CONFIG.useMock;
const MOCK_MANAGER = "Trần Minh Quân";
const list = <T>(request: () => Promise<PageResponse<T>>, sample: T[]) =>
  mock ? Promise.resolve(sample.map((item) => ({ ...item }))) : request().then((res) => res.content);

// Bản sao trong bộ nhớ để thao tác ở chế độ mẫu thấy được kết quả.
const users: UserProfile[] = MOCK_USERS.map((item) => ({ ...item }));
const incidents = MOCK_INCIDENTS.map((item) => ({ ...item }));
const routeChanges = MOCK_ROUTE_CHANGES.map((item) => ({ ...item }));
const notifications = MOCK_NOTIFICATIONS.map((item) => ({ ...item }));
const countries: CountryRecord[] = MOCK_COUNTRIES.map((item) => ({ ...item, nameVi: item.nameVi ?? null }));
const cities: CityRecord[] = MOCK_CITIES.map((item) => ({
  ...item,
  nameVi: item.nameVi ?? null,
  region: item.region ?? null,
  countryName: countries.find((c) => c.id === item.countryId)?.name ?? "",
}));

function must<T extends { id: string }>(items: T[], id: string): T {
  const found = items.find((item) => item.id === id);
  if (!found) throw new ApiError({ message: "Không tìm thấy dữ liệu", status: 404, code: 0 });
  return found;
}

export const managerService = {
  vehicles: () => list(managerApi.vehicles, MOCK_VEHICLES),
  notifications: () => list(managerApi.notifications, notifications),
  async readNotification(id: string) {
    if (!mock) return void (await managerApi.readNotification(id));
    must(notifications, id).read = true;
  },
  async readAllNotifications() {
    if (!mock) return void (await managerApi.readAllNotifications());
    notifications.forEach((item) => (item.read = true));
  },
  revenue: (from: string, to: string) => (mock ? Promise.resolve(MOCK_REVENUE) : managerApi.revenue(from, to)),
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
    const resolved = status === "RESOLVED" ? { resolutionNote: note, resolvedByName: MOCK_MANAGER, resolvedAt: new Date().toISOString() } : {};
    Object.assign(incident, { status, ...resolved });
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
    // Đơn chưa duyệt thì chưa nộp gì, đơn đã qua thẩm định thì đạt hết.
    const force = order.status === "PENDING" ? "MISSING" : order.status === "DOC_PROCESSING" ? null : "APPROVED";
    const horses = order.horses.map((horse) => ({
      horseId: horse.horseId,
      horseName: horse.horseName,
      documents: MOCK_CHECKLIST.horses[0].documents.map((doc) => {
        const base = { ...doc, id: `${horse.horseId}-${doc.id}` };
        if (!force) return base;
        const empty = force === "MISSING";
        return {
          ...base,
          approvalStatus: force,
          rejectReason: null,
          docNumber: empty ? null : (doc.docNumber ?? "HC-2026-001"),
          agency: empty ? null : (doc.agency ?? "QUARANTINE_UNIT"),
          agencyRefNo: empty ? null : doc.agencyRefNo,
          uploadedByName: empty ? null : (doc.uploadedByName ?? "Khách nộp"),
          verifiedByName: empty ? null : "Nguyễn Thảo Vy",
        } as const;
      }),
    }));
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
  regulations: (countryId: string) =>
    list(
      () => managerApi.regulations(countryId),
      MOCK_REGULATIONS.filter((item) => item.countryId === countryId && item.active),
    ),
  tracking: async (orderId: string) => (mock ? (orderId === "ord-0141" ? MOCK_TRUCK_TRACKING : MOCK_TRACKING) : (await managerApi.tracking(orderId)).trips),
  handover: (tripId: string) => (mock ? Promise.resolve(MOCK_HANDOVER) : managerApi.handover(tripId)),
  async setFinalCost(orderId: string, actualCost: number) {
    if (!mock) await managerApi.setFinalCost(orderId, actualCost);
  },
};
