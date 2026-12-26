"use client";

import { apiRequest } from "@/api/client";
import { toQuery } from "@/lib/utils";
import type { PageResponse } from "@/types/api";
import type { Regulation, UserProfile, UserStatus, Vehicle } from "@/types/domain";
import type {
  CityInput,
  CityRecord,
  CostReport,
  CountryInput,
  CountryRecord,
  Customer,
  DocumentChecklist,
  Handover,
  Horse,
  Incident,
  IncidentStatus,
  Notification,
  OnTimeReport,
  RevenueReport,
  RouteChange,
  StaffUserInput,
  TripTracking,
} from "@/types/manager";

const page = <T>(path: string, params: object = {}) =>
  apiRequest<PageResponse<T>>(`${path}${toQuery({ size: 100, ...params })}`);
const enc = encodeURIComponent;

/** Endpoint của các màn Quản lý điều hành (ngoài đơn vận chuyển). */
export const managerApi = {
  vehicles: () => page<Vehicle>("/vehicles"),
  notifications: () => page<Notification>("/notifications"),
  readNotification: (id: string) => apiRequest<unknown>(`/notifications/${enc(id)}/read`, { method: "PATCH" }),
  readAllNotifications: () => apiRequest<unknown>("/notifications/read-all", { method: "PATCH" }),
  revenue: (from: string, to: string) =>
    apiRequest<RevenueReport>(`/reports/revenue${toQuery({ from, to, groupBy: "MONTH" })}`),
  costs: (from: string, to: string) => apiRequest<CostReport>(`/reports/costs${toQuery({ from, to })}`),
  onTime: (from: string, to: string) =>
    apiRequest<OnTimeReport>(`/reports/on-time-delivery${toQuery({ from, to })}`),
  incidents: () => page<Incident>("/incidents"),
  incident: (id: string) => apiRequest<Incident>(`/incidents/${enc(id)}`),
  setIncidentStatus: (id: string, status: IncidentStatus, resolutionNote: string) =>
    apiRequest<Incident>(`/incidents/${enc(id)}/status`, { method: "PATCH", body: { status, resolutionNote } }),
  routeChanges: (incidentId?: string) => page<RouteChange>("/route-changes", { incidentId }),
  decideRouteChange: (id: string, action: "approve" | "reject", decisionNote: string) =>
    apiRequest<RouteChange>(`/route-changes/${enc(id)}/${action}`, { method: "POST", body: { decisionNote } }),
  users: () => page<UserProfile>("/users"),
  createUser: (body: StaffUserInput) => apiRequest<UserProfile>("/users", { method: "POST", body }),
  setUserStatus: (id: string, status: UserStatus) =>
    apiRequest<UserProfile>(`/users/${enc(id)}/status`, { method: "PATCH", body: { status } }),
  customers: () => page<Customer>("/customers"),
  horses: () => page<Horse>("/horses"),
  countries: () => page<CountryRecord>("/admin/countries"),
  saveCountry: (id: string | null, body: CountryInput) =>
    apiRequest<CountryRecord>(id ? `/admin/countries/${enc(id)}` : "/admin/countries", {
      method: id ? "PUT" : "POST",
      body,
    }),
  cities: () => page<CityRecord>("/admin/cities"),
  saveCity: (id: string | null, body: CityInput) =>
    apiRequest<CityRecord>(id ? `/admin/cities/${enc(id)}` : "/admin/cities", {
      method: id ? "PUT" : "POST",
      body,
    }),
  documents: (orderId: string) => apiRequest<DocumentChecklist>(`/orders/${enc(orderId)}/documents`),
  regulations: (countryId: string) => page<Regulation>("/regulations", { countryId, active: true }),
  tracking: (orderId: string) => apiRequest<{ trips: TripTracking[] }>(`/orders/${enc(orderId)}/tracking`),
  handover: (tripId: string) => apiRequest<Handover>(`/trips/${enc(tripId)}/handover`),
  setFinalCost: (orderId: string, actualCost: number) =>
    apiRequest<unknown>(`/orders/${enc(orderId)}/final-cost`, { method: "PATCH", body: { actualCost } }),
};
