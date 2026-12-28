"use client";

import { apiRequest } from "@/api/client";
import { everyPage, toQuery } from "@/lib/utils";
import type { PageResponse } from "@/types/api";
import type { Regulation, UserProfile, UserStatus, Vehicle } from "@/types/domain";
import type {
  CityInput,
  CityRecord,
  CostReport,
  CountryInput,
  CountryRecord,
  DocumentAgency,
  Customer,
  DocumentChecklist,
  DocumentUploadInput,
  PlaceOption,
  RegulationInput,
  Handover,
  Horse,
  Incident,
  IncidentStatus,
  Notification,
  OnTimeReport,
  RevenueGroupBy,
  RevenueReport,
  RouteChange,
  IncidentInput,
  RouteChangeInput,
  StaffUserInput,
  TripTracking,
} from "@/types/manager";

const all = <T>(path: string, params: object = {}) =>
  everyPage((page) => apiRequest<PageResponse<T>>(`${path}${toQuery({ page, size: 100, ...params })}`));
const enc = encodeURIComponent;

/** Endpoint của các màn Quản lý điều hành (ngoài đơn vận chuyển). */
export const managerApi = {
  vehicles: () => all<Vehicle>("/vehicles"),
  notifications: () => all<Notification>("/notifications"),
  unreadCount: () => apiRequest<{ unreadCount: number }>("/notifications/unread-count"),
  readNotification: (id: string) => apiRequest<unknown>(`/notifications/${enc(id)}/read`, { method: "PATCH" }),
  readAllNotifications: () => apiRequest<unknown>("/notifications/read-all", { method: "PATCH" }),
  revenue: (from: string, to: string, groupBy: RevenueGroupBy) =>
    apiRequest<RevenueReport>(`/reports/revenue${toQuery({ from, to, groupBy })}`),
  costs: (from: string, to: string) => apiRequest<CostReport>(`/reports/costs${toQuery({ from, to })}`),
  onTime: (from: string, to: string) =>
    apiRequest<OnTimeReport>(`/reports/on-time-delivery${toQuery({ from, to })}`),
  incidents: () => all<Incident>("/incidents"),
  incident: (id: string) => apiRequest<Incident>(`/incidents/${enc(id)}`),
  setIncidentStatus: (id: string, status: IncidentStatus, resolutionNote: string) =>
    apiRequest<Incident>(`/incidents/${enc(id)}/status`, { method: "PATCH", body: { status, resolutionNote } }),
  reportIncident: (tripId: string, body: IncidentInput) => apiRequest<Incident>(`/trips/${enc(tripId)}/incidents`, { method: "POST", body }),
  proposeRouteChange: (incidentId: string, body: RouteChangeInput) =>
    apiRequest<RouteChange>(`/incidents/${enc(incidentId)}/route-change`, { method: "POST", body }),
  routeChanges: (incidentId?: string) => all<RouteChange>("/route-changes", { incidentId }),
  decideRouteChange: (id: string, action: "approve" | "reject", decisionNote: string) =>
    apiRequest<RouteChange>(`/route-changes/${enc(id)}/${action}`, { method: "POST", body: { decisionNote } }),
  users: () => all<UserProfile>("/users"),
  createUser: (body: StaffUserInput) => apiRequest<UserProfile>("/users", { method: "POST", body }),
  setUserStatus: (id: string, status: UserStatus) =>
    apiRequest<UserProfile>(`/users/${enc(id)}/status`, { method: "PATCH", body: { status } }),
  customers: () => all<Customer>("/customers"),
  horses: () => all<Horse>("/horses"),
  countries: () => all<CountryRecord>("/admin/countries"),
  saveCountry: (id: string | null, body: CountryInput) =>
    apiRequest<CountryRecord>(id ? `/admin/countries/${enc(id)}` : "/admin/countries", {
      method: id ? "PUT" : "POST",
      body,
    }),
  cities: () => all<CityRecord>("/admin/cities"),
  saveCity: (id: string | null, body: CityInput) =>
    apiRequest<CityRecord>(id ? `/admin/cities/${enc(id)}` : "/admin/cities", {
      method: id ? "PUT" : "POST",
      body,
    }),
  documents: (orderId: string) => apiRequest<DocumentChecklist>(`/orders/${enc(orderId)}/documents`),
  uploadDocument: (id: string, input: DocumentUploadInput) => {
    const form = new FormData();
    for (const [key, value] of Object.entries(input)) if (value) form.append(key, value);
    return apiRequest(`/documents/${enc(id)}/upload`, { method: "POST", body: form });
  },
  submitDocument: (id: string, agency: DocumentAgency, agencyRefNo: string) =>
    apiRequest(`/documents/${enc(id)}/submit`, { method: "PATCH", body: { agency, agencyRefNo } }),
  reviewDocument: (id: string, rejectReason: string | null) =>
    apiRequest(`/documents/${enc(id)}/review`, {
      method: "PATCH",
      body: rejectReason ? { decision: "REJECTED", rejectReason } : { decision: "APPROVED" },
    }),
  remindDocuments: (orderId: string) => apiRequest(`/orders/${enc(orderId)}/documents/remind`, { method: "POST" }),
  allRegulations: () => all<Regulation>("/regulations"),
  saveRegulation: (id: string | null, body: RegulationInput) =>
    apiRequest<Regulation>(id ? `/regulations/${enc(id)}` : "/regulations", { method: id ? "PUT" : "POST", body }),
  deactivateRegulation: (id: string) => apiRequest(`/regulations/${enc(id)}`, { method: "DELETE" }),
  placeCountries: async () => {
    const scopes = await Promise.all(["DOMESTIC", "INTERNATIONAL"].map((scope) => apiRequest<PlaceOption[]>(`/countries?scope=${scope}`)));
    return scopes.flat();
  },
  placeCities: (countryId: string) => apiRequest<PlaceOption[]>(`/countries/${enc(countryId)}/cities`),
  regulations: (countryId: string) => all<Regulation>("/regulations", { countryId, active: true }),
  tracking: (orderId: string) => apiRequest<{ trips: TripTracking[] }>(`/orders/${enc(orderId)}/tracking`),
  handover: (tripId: string) => apiRequest<Handover>(`/trips/${enc(tripId)}/handover`),
  setFinalCost: (orderId: string, actualCost: number) =>
    apiRequest<unknown>(`/orders/${enc(orderId)}/final-cost`, { method: "PATCH", body: { actualCost } }),
};
