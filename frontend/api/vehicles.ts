"use client";

import { apiRequest } from "@/api/client";
import type { Vehicle } from "@/types/domain";
import type { VehicleInput } from "@/types/trip";

const vehicle = (id: string) => `/vehicles/${encodeURIComponent(id)}`;

export const vehiclesApi = {
  // Tạo mới luôn là Sẵn sàng, máy chủ bỏ qua trường `status`.
  create: (body: VehicleInput) => apiRequest<Vehicle>("/vehicles", { method: "POST", body }),
  update: (id: string, body: VehicleInput) => apiRequest<Vehicle>(vehicle(id), { method: "PUT", body }),
  remove: (id: string) => apiRequest(vehicle(id), { method: "DELETE" }),
};
