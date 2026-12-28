"use client";

import { apiRequest } from "@/api/client";
import type { Country, OrderDetail } from "@/types/domain";
import type {
  CustomerHandover,
  CustomerNotification,
  CustomerProfile,
  CustomerProfileInput,
  CustomerTrip,
  HorseInput,
  OrderInput,
} from "@/types/customer";
import type { Horse } from "@/types/manager";
import type { PageResponse } from "@/types/api";
import { everyPage, toQuery } from "@/lib/utils";

const enc = encodeURIComponent;

/** Endpoint chỉ Khách hàng dùng; phần đọc chung nằm ở `ordersApi` và `managerApi`. */
export const customerApi = {
  createOrder: (body: OrderInput) => apiRequest<OrderDetail>("/orders", { method: "POST", body }),
  updateOrder: (id: string, body: OrderInput) => apiRequest<OrderDetail>(`/orders/${enc(id)}`, { method: "PUT", body }),
  tracking: (orderId: string) => apiRequest<{ trips: CustomerTrip[] }>(`/orders/${enc(orderId)}/tracking`),
  handover: (tripId: string) => apiRequest<CustomerHandover>(`/trips/${enc(tripId)}/handover`),
  confirmHandover: (id: string, body: { rating: number | null; feedback: string | null }) =>
    apiRequest<CustomerHandover>(`/handovers/${enc(id)}/confirm`, { method: "POST", body }),
  saveHorse: (id: string | null, body: HorseInput) =>
    apiRequest<Horse>(id ? `/horses/${enc(id)}` : "/horses", { method: id ? "PUT" : "POST", body }),
  deleteHorse: (id: string) => apiRequest<void>(`/horses/${enc(id)}`, { method: "DELETE" }),
  profile: () => apiRequest<CustomerProfile>("/customers/profile"),
  saveProfile: (body: CustomerProfileInput) => apiRequest<CustomerProfile>("/customers/profile", { method: "PUT", body }),
  countries: (scope: "DOMESTIC" | "INTERNATIONAL") => apiRequest<Country[]>(`/countries?scope=${scope}`),
  notifications: () =>
    everyPage((page) => apiRequest<PageResponse<CustomerNotification>>(`/notifications${toQuery({ page, size: 100 })}`)),
};
