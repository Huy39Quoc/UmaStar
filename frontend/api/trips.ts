"use client";

import { apiRequest } from "@/api/client";
import { toQuery } from "@/lib/utils";
import type { PageResponse } from "@/types/api";
import type { AssignmentRole, HorseConditionLog, LiveTrip, StatusLogInput, StopInput, StopStatus, Trip, TripInput } from "@/types/trip";

const trip = (id: string) => `/trips/${encodeURIComponent(id)}`;

export const tripsApi = {
  // Hai API đọc dưới đây backend chưa có (BACKEND_GAPS.md).
  list: (page: number) => apiRequest<PageResponse<Trip>>(`/trips${toQuery({ page, size: 100 })}`),
  get: (id: string) => apiRequest<Trip>(trip(id)),

  tracking: (id: string) => apiRequest<LiveTrip>(`${trip(id)}/tracking`),
  horseConditions: (id: string, page: number) =>
    apiRequest<PageResponse<HorseConditionLog>>(`${trip(id)}/horse-conditions${toQuery({ page, size: 100, sort: "recordedAt,desc" })}`),
  report: (id: string, body: StatusLogInput) => apiRequest(`${trip(id)}/status-logs`, { method: "POST", body }),

  adjustStop: (id: string, stopId: string, status: StopStatus, reason: string) =>
    apiRequest(`${trip(id)}/stops/${encodeURIComponent(stopId)}/status`, { method: "PATCH", body: { status, reason } }),

  create: (orderId: string, body: TripInput) =>
    apiRequest<{ id: string }>(`/orders/${encodeURIComponent(orderId)}/trips`, { method: "POST", body }),
  update: (id: string, body: TripInput) => apiRequest(trip(id), { method: "PUT", body }),
  confirm: (id: string) => apiRequest(`${trip(id)}/confirm`, { method: "POST" }),
  cancel: (id: string, reason: string) => apiRequest(`${trip(id)}/cancel`, { method: "POST", body: { reason } }),
  addStop: (id: string, body: StopInput & { sequenceNo?: number }) => apiRequest(`${trip(id)}/stops`, { method: "POST", body }),
  updateStop: (id: string, stopId: string, body: StopInput) =>
    apiRequest(`${trip(id)}/stops/${encodeURIComponent(stopId)}`, { method: "PUT", body }),
  deleteStop: (id: string, stopId: string) => apiRequest(`${trip(id)}/stops/${encodeURIComponent(stopId)}`, { method: "DELETE" }),
  reorderStops: (id: string, stops: { stopId: string; plannedArrival: string; plannedDeparture: string | null }[]) =>
    apiRequest(`${trip(id)}/stops/reorder`, { method: "PATCH", body: { stops } }),
  assign: (id: string, userId: string, assignmentRole: AssignmentRole) =>
    apiRequest(`${trip(id)}/assignments`, { method: "POST", body: { userId, assignmentRole } }),
  unassign: (id: string, assignmentId: string) =>
    apiRequest(`${trip(id)}/assignments/${encodeURIComponent(assignmentId)}`, { method: "DELETE" }),
};
