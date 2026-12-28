"use client";

import { ApiError } from "@/api/client";
import { ordersApi } from "@/api/orders";
import { MOCK_ORDER_DETAILS, MOCK_USERS } from "@/const";
import { APP_CONFIG } from "@/lib/config";
import type { PageResponse } from "@/types/api";
import type {
  ApproveOrderRequest,
  AssignOrderRequest,
  OrderDetail,
  OrderSearchParams,
  OrderSummary,
  Role,
  SummaryReport,
  UserProfile,
} from "@/types/domain";

// Dữ liệu mẫu giữ trong bộ nhớ để duyệt / từ chối thấy được kết quả.
const mockOrders = MOCK_ORDER_DETAILS.map((item) => ({ ...item }));

function findMock(id: string): OrderDetail {
  const found = mockOrders.find((item) => item.id === id);
  if (!found) throw new ApiError({ message: "Không tìm thấy đơn vận chuyển", status: 404, code: 0 });
  return found;
}

function updateMock(id: string, patch: Partial<OrderDetail>): OrderDetail {
  return { ...Object.assign(findMock(id), patch) };
}

function mockStaff(id: string | undefined) {
  const user = MOCK_USERS.find((item) => item.id === id);
  return user ? { id: user.id, fullName: user.fullName, email: user.email, role: user.role } : undefined;
}

/** Chế độ mẫu: đủ giấy tờ thì đơn tự sang Sẵn sàng, như máy chủ. */
export function markMockOrderReady(id: string) {
  updateMock(id, { status: "READY" });
}

export const orderService = {
  async search(params: OrderSearchParams): Promise<PageResponse<OrderSummary>> {
    if (!APP_CONFIG.useMock) return ordersApi.search(params);
    const keyword = params.keyword?.trim().toLowerCase() ?? "";
    const [field, direction] = (params.sort ?? "createdAt,desc").split(",") as [keyof OrderSummary, string];
    const matched = mockOrders.filter(
      (item) =>
        (!params.status || item.status === params.status) &&
        (!params.transportType || item.transportType === params.transportType) &&
        (!params.departureFrom || item.requestedDeparture.slice(0, 10) >= params.departureFrom) &&
        `${item.orderCode} ${item.customerName} ${item.horses.map((horse) => `${horse.horseName} ${horse.microchipNo}`).join(" ")}`
          .toLowerCase()
          .includes(keyword),
    );
    // Sắp mặc định giữ nguyên thứ tự dữ liệu mẫu.
    if (params.sort && params.sort !== "createdAt,desc") {
      matched.sort((a, b) => String(a[field]).localeCompare(String(b[field])) * (direction === "asc" ? 1 : -1));
    }
    const size = params.size ?? 20;
    const page = params.page ?? 0;
    const totalPages = Math.ceil(matched.length / size);
    return {
      content: matched.slice(page * size, (page + 1) * size),
      page,
      size,
      totalElements: matched.length,
      totalPages,
      first: page === 0,
      last: page + 1 >= totalPages,
    };
  },

  async get(id: string): Promise<OrderDetail> {
    return APP_CONFIG.useMock ? { ...findMock(id) } : ordersApi.get(id);
  },

  async approve(id: string, body: ApproveOrderRequest): Promise<OrderDetail> {
    if (!APP_CONFIG.useMock) return ordersApi.approve(id, body);
    return updateMock(id, {
      status: "DOC_PROCESSING",
      quotedPrice: body.quotedPrice,
      currency: body.currency,
      specialist: mockStaff(body.specialistId) ?? null,
      coordinator: mockStaff(body.coordinatorId) ?? null,
      approvedAt: new Date().toISOString(),
    });
  },

  async reject(id: string, reason: string): Promise<OrderDetail> {
    if (!APP_CONFIG.useMock) return ordersApi.reject(id, reason);
    return updateMock(id, { status: "REJECTED", rejectReason: reason });
  },

  async cancel(id: string, reason: string): Promise<OrderDetail> {
    if (!APP_CONFIG.useMock) return ordersApi.cancel(id, reason);
    return updateMock(id, { status: "CANCELLED", cancelReason: reason });
  },

  async assign(id: string, body: AssignOrderRequest): Promise<OrderDetail> {
    if (!APP_CONFIG.useMock) return ordersApi.assign(id, body);
    const current = findMock(id);
    return updateMock(id, {
      specialist: mockStaff(body.specialistId) ?? current.specialist,
      coordinator: mockStaff(body.coordinatorId) ?? current.coordinator,
    });
  },

  async staff(role: Role): Promise<UserProfile[]> {
    if (APP_CONFIG.useMock) {
      return MOCK_USERS.filter((item) => item.role === role && item.status === "ACTIVE");
    }
    return ordersApi.staff(role);
  },

  async summary(): Promise<SummaryReport> {
    if (!APP_CONFIG.useMock) return ordersApi.summary();
    return {
      generatedAt: new Date().toISOString(),
      ordersByStatus: { PENDING: mockOrders.filter((item) => item.status === "PENDING").length },
      activeTrips: 1,
      openIncidents: 1,
      highSeverityOpenIncidents: 1,
      pendingRouteChanges: 1,
      last30Days: {
        from: "2026-11-25",
        to: "2026-12-25",
        completedOrders: 6,
        revenue: [{ currency: "USD", orderCount: 6, totalRevenue: 141000 }],
        onTimeRatePercent: 94.4,
      },
    };
  },
};
