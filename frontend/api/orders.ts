"use client";

import { apiRequest } from "@/api/client";
import { everyPage, toQuery } from "@/lib/utils";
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

/** Đơn vận chuyển và các dữ liệu Manager cần khi duyệt đơn. */
export const ordersApi = {
  search: (params: OrderSearchParams) =>
    apiRequest<PageResponse<OrderSummary>>(`/orders${toQuery(params)}`),
  get: (id: string) => apiRequest<OrderDetail>(`/orders/${encodeURIComponent(id)}`),
  approve: (id: string, body: ApproveOrderRequest) =>
    apiRequest<OrderDetail>(`/orders/${encodeURIComponent(id)}/approve`, { method: "POST", body }),
  reject: (id: string, reason: string) =>
    apiRequest<OrderDetail>(`/orders/${encodeURIComponent(id)}/reject`, { method: "POST", body: { reason } }),
  cancel: (id: string, reason: string) =>
    apiRequest<OrderDetail>(`/orders/${encodeURIComponent(id)}/cancel`, { method: "POST", body: { reason } }),
  assign: (id: string, body: AssignOrderRequest) =>
    apiRequest<OrderDetail>(`/orders/${encodeURIComponent(id)}/assign`, { method: "PATCH", body }),
  staff: (role: Role) =>
    everyPage((page) => apiRequest<PageResponse<UserProfile>>(`/users${toQuery({ role, status: "ACTIVE", page, size: 100 })}`)),
  summary: () => apiRequest<SummaryReport>("/reports/summary"),
};
