"use client";

import { ApiError } from "@/api/client";
import { customerApi } from "@/api/customer";
import { validateUploadFile } from "@/api/files";
import { managerApi } from "@/api/manager";
import { ordersApi } from "@/api/orders";
import { MOCK_CITIES, MOCK_COUNTRIES } from "@/const/mock-locations";
import {
  MOCK_MY_DOCUMENTS,
  MOCK_MY_HANDOVERS,
  MOCK_MY_HEALTH,
  MOCK_MY_HORSES,
  MOCK_MY_NOTIFICATIONS,
  MOCK_MY_ORDERS,
  MOCK_MY_PROFILE,
  MOCK_MY_TRIPS,
} from "@/const/mock-customer";
import { APP_CONFIG } from "@/lib/config";
import { canCancel, canEdit, canUpload, horseConflict, isActive, orderProblems } from "@/lib/customer-rules";
import { everyPage } from "@/lib/utils";
import { tripService } from "@/services/trip.service";
import type {
  CustomerHandover,
  CustomerNotification,
  CustomerOverview,
  CustomerProfile,
  CustomerProfileInput,
  HorseInput,
  OrderDossier,
  OrderInput,
} from "@/types/customer";
import type { Country, OrderDetail } from "@/types/domain";
import type { DocumentChecklist, DocumentUploadInput, Horse } from "@/types/manager";

const mock = APP_CONFIG.useMock;

// Bản sao trong bộ nhớ để thao tác ở chế độ mẫu thấy được kết quả.
const store = structuredClone({
  orders: MOCK_MY_ORDERS,
  horses: MOCK_MY_HORSES,
  documents: MOCK_MY_DOCUMENTS,
  handovers: MOCK_MY_HANDOVERS,
  notifications: MOCK_MY_NOTIFICATIONS,
  profile: MOCK_MY_PROFILE,
});

function fail(message: string, status = 409): never {
  throw new ApiError({ message, status, code: 0 });
}

function must<T extends { id: string }>(items: T[], id: string, label: string): T {
  return items.find((item) => item.id === id) ?? fail(`Không tìm thấy ${label}`, 404);
}

function mockChecklist(order: OrderDetail): DocumentChecklist {
  const horses = structuredClone(store.documents[order.id] ?? []);
  const all = horses.flatMap((item) => item.documents);
  const count = (status: string) => all.filter((item) => item.approvalStatus === status).length;
  return {
    orderId: order.id,
    orderCode: order.orderCode,
    orderStatus: order.status,
    totalCount: all.length,
    approvedCount: count("APPROVED"),
    missingCount: count("MISSING"),
    rejectedCount: count("REJECTED"),
    horses,
  };
}

function mockPlace(countryId: string, cityId: string, address: string | null) {
  const country = MOCK_COUNTRIES.find((item) => item.id === countryId);
  const city = MOCK_CITIES.find((item) => item.id === cityId);
  if (!country || !city) fail("Không tìm thấy địa điểm", 404);
  return { countryId, countryName: country.nameVi, cityId, cityName: city.nameVi, address };
}

/** Phần của đơn lấy từ dữ liệu khách nhập, sau khi qua cùng các quy tắc với máy chủ. */
function mockOrderFields(input: OrderInput, id: string | null) {
  const problem = Object.values(orderProblems(input))[0];
  if (problem) fail(problem, 400);
  const taken = input.horses.find((item) => horseConflict(item.horseId, input.requestedDeparture, input.requestedArrival, store.orders, id));
  if (taken) fail("Ngựa đã nằm trong đơn vận chuyển khác trùng thời gian");
  return {
    origin: mockPlace(input.originCountryId, input.originCityId, input.originAddress),
    destination: mockPlace(input.destCountryId, input.destCityId, input.destAddress),
    transportType: input.originCountryId === input.destCountryId ? ("DOMESTIC" as const) : ("INTERNATIONAL" as const),
    requestedDeparture: input.requestedDeparture,
    requestedArrival: input.requestedArrival,
    specialRequirements: input.specialRequirements,
    horseCount: input.horses.length,
    horses: input.horses.map((item) => {
      const horse = must(store.horses, item.horseId, "ngựa");
      return { ...item, horseName: horse.name, microchipNo: horse.microchipNo, stallNumber: null };
    }),
    updatedAt: new Date().toISOString(),
  };
}

export const customerService = {
  // shortcut: danh sách đơn của máy chủ không kèm ngựa nên mở từng đơn, cần API tổng hợp khi khách có hàng trăm đơn.
  async orders(): Promise<OrderDetail[]> {
    if (mock) return structuredClone(store.orders);
    const summaries = await everyPage((page) => ordersApi.search({ page, size: 100 }));
    return Promise.all(summaries.map((item) => ordersApi.get(item.id)));
  },

  async order(id: string): Promise<OrderDetail> {
    return mock ? structuredClone(must(store.orders, id, "đơn vận chuyển")) : ordersApi.get(id);
  },

  async documents(orderId: string): Promise<DocumentChecklist> {
    return mock ? mockChecklist(must(store.orders, orderId, "đơn vận chuyển")) : managerApi.documents(orderId);
  },

  async overview(): Promise<CustomerOverview> {
    const [orders, horses] = await Promise.all([customerService.orders(), customerService.horses()]);
    const lists = await Promise.all(orders.filter((item) => isActive(item.status)).map((item) => customerService.documents(item.id)));
    return { orders, horses, documents: Object.fromEntries(lists.map((item) => [item.orderId, item])) };
  },

  async dossier(id: string): Promise<OrderDossier> {
    const [order, documents, allTrips] = await Promise.all([
      customerService.order(id),
      customerService.documents(id),
      mock ? structuredClone(MOCK_MY_TRIPS[id] ?? []) : customerApi.tracking(id).then((item) => item.trips),
    ]);
    const trips = allTrips.filter((item) => item.status !== "CANCELLED");
    const started = trips.filter((item) => item.status !== "PLANNED");
    const [handovers, health] = await Promise.all([
      Promise.all(trips.filter((item) => item.status === "DELIVERED").map((item) => customerService.handover(item.tripId))),
      Promise.all(started.map((item) => (mock ? (MOCK_MY_HEALTH[item.tripId] ?? []) : tripService.horseConditions(item.tripId)))),
    ]);
    return {
      order,
      documents,
      trips,
      handovers: handovers.filter((item) => item !== null),
      health: health.flat().sort((a, b) => b.recordedAt.localeCompare(a.recordedAt)),
    };
  },

  /** `null` khi chặng chưa có biên bản. */
  async handover(tripId: string): Promise<CustomerHandover | null> {
    if (mock) return structuredClone(store.handovers.find((item) => item.tripId === tripId) ?? null);
    return customerApi.handover(tripId).catch((cause: unknown) => {
      if (cause instanceof ApiError && cause.status === 404) return null;
      throw cause;
    });
  },

  async confirmHandover(id: string, rating: number | null, feedback: string | null) {
    if (!mock) return void (await customerApi.confirmHandover(id, { rating, feedback }));
    const handover = must(store.handovers, id, "biên bản bàn giao");
    if (handover.confirmedByCustomer) fail("Biên bản này đã được xác nhận");
    Object.assign(handover, { confirmedByCustomer: true, confirmedAt: new Date().toISOString(), rating, feedback });
    const order = store.orders.find((item) => MOCK_MY_TRIPS[item.id]?.some((trip) => trip.tripId === handover.tripId));
    const left = store.handovers.some((item) => !item.confirmedByCustomer && MOCK_MY_TRIPS[order?.id ?? ""]?.some((trip) => trip.tripId === item.tripId));
    if (order?.status === "DELIVERED" && !left) order.status = "COMPLETED";
  },

  /** `id` null là đặt chuyến mới. Trả về mã đơn để mở. */
  async saveOrder(id: string | null, input: OrderInput): Promise<string> {
    if (!mock) return (await (id ? customerApi.updateOrder(id, input) : customerApi.createOrder(input))).id;
    const fields = mockOrderFields(input, id);
    if (id) {
      const order = must(store.orders, id, "đơn vận chuyển");
      if (!canEdit(order.status)) fail("Chỉ sửa được đơn đang chờ duyệt");
      Object.assign(order, fields);
      return id;
    }
    const sequence = 248 + store.orders.length;
    const created: OrderDetail = {
      ...fields,
      id: `my-${sequence}`,
      orderCode: `ORD-2026-0${sequence}`,
      customerId: store.profile.id,
      customerName: store.profile.organizationName,
      status: "PENDING",
      quotedPrice: null,
      currency: null,
      createdAt: fields.updatedAt,
      rejectReason: null,
      cancelReason: null,
      approvedAt: null,
      specialist: null,
      coordinator: null,
      assignedAt: null,
    };
    store.orders.unshift(created);
    return created.id;
  },

  async cancelOrder(id: string, reason: string) {
    if (!mock) return void (await ordersApi.cancel(id, reason));
    const order = must(store.orders, id, "đơn vận chuyển");
    if (!canCancel(order.status)) fail("Đơn đã sẵn sàng khởi hành, vui lòng liên hệ UmaStar để hủy", 403);
    Object.assign(order, { status: "CANCELLED", cancelReason: reason });
  },

  async uploadDocument(id: string, input: DocumentUploadInput) {
    const invalid = validateUploadFile(input.file, "DOCUMENT");
    if (invalid) fail(invalid, 400);
    if (!mock) return void (await managerApi.uploadDocument(id, input));
    const document = Object.values(store.documents).flat().flatMap((item) => item.documents).find((item) => item.id === id);
    if (!document) fail("Không tìm thấy giấy tờ", 404);
    if (!canUpload(document.approvalStatus)) fail("Giấy tờ này đang được xử lý");
    Object.assign(document, {
      approvalStatus: "SUBMITTED",
      docNumber: input.docNumber,
      docTypeOther: input.docTypeOther ?? document.docTypeOther,
      issueDate: input.issueDate ?? null,
      expiryDate: input.expiryDate ?? null,
      fileUrl: URL.createObjectURL(input.file),
      submittedAt: new Date().toISOString(),
      rejectReason: null,
    });
  },

  async horses(): Promise<Horse[]> {
    return mock ? structuredClone(store.horses) : managerApi.horses();
  },

  async saveHorse(id: string | null, input: HorseInput) {
    if (!mock) return void (await customerApi.saveHorse(id, input));
    if (store.horses.some((item) => item.microchipNo === input.microchipNo && item.id !== id)) fail("Số microchip này đã được đăng ký");
    if (id) Object.assign(must(store.horses, id, "ngựa"), input);
    else store.horses.push({ id: `my-h${Date.now()}`, ownerName: store.profile.organizationName, ...input });
  },

  async deleteHorse(id: string) {
    if (!mock) return customerApi.deleteHorse(id);
    if (store.orders.some((order) => order.horses.some((item) => item.horseId === id))) {
      fail("Ngựa đã từng tham gia đơn vận chuyển nên không thể xóa để giữ lịch sử vận chuyển");
    }
    store.horses = store.horses.filter((item) => item.id !== id);
  },

  async profile(): Promise<CustomerProfile> {
    return mock ? structuredClone(store.profile) : customerApi.profile();
  },

  async saveProfile({ countryId, ...input }: CustomerProfileInput) {
    if (!mock) return void (await customerApi.saveProfile({ ...input, countryId }));
    Object.assign(store.profile, input, { country: MOCK_COUNTRIES.find((item) => item.id === countryId) ?? null });
  },

  /** Nước sở tại và các nước đối tác: hai nhóm có luật tuyến khác nhau. */
  async countries(): Promise<{ home: Country[]; partners: Country[] }> {
    if (mock) return { home: MOCK_COUNTRIES.filter((item) => item.homeCountry), partners: MOCK_COUNTRIES.filter((item) => item.partner && !item.homeCountry) };
    const [home, partners] = await Promise.all([customerApi.countries("DOMESTIC"), customerApi.countries("INTERNATIONAL")]);
    return { home, partners };
  },

  async notifications(): Promise<CustomerNotification[]> {
    return mock ? structuredClone(store.notifications) : customerApi.notifications();
  },

  async unreadCount(): Promise<number> {
    return mock ? store.notifications.filter((item) => !item.read).length : (await managerApi.unreadCount()).unreadCount;
  },

  async readNotification(id: string) {
    if (!mock) return void (await managerApi.readNotification(id));
    must(store.notifications, id, "thông báo").read = true;
  },

  async readAllNotifications() {
    if (!mock) return void (await managerApi.readAllNotifications());
    store.notifications.forEach((item) => (item.read = true));
  },
};
