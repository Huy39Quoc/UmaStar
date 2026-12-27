"use client";

import { ApiError } from "@/api/client";
import { vehiclesApi } from "@/api/vehicles";
import { MOCK_VEHICLES } from "@/const/mock-vehicles";
import { APP_CONFIG } from "@/lib/config";
import { tripService } from "@/services/trip.service";
import type { VehicleInput } from "@/types/trip";

const mock = APP_CONFIG.useMock;

function fail(message: string): never {
  throw new ApiError({ message, status: 409, code: 0 });
}

// Chế độ mẫu sửa thẳng danh sách mẫu để màn lập chuyến thấy cùng dữ liệu.
export const vehicleService = {
  /** `id` null là thêm mới. */
  async save(id: string | null, input: VehicleInput) {
    if (!mock) return void (await (id ? vehiclesApi.update(id, input) : vehiclesApi.create(input)));
    const code = input.codeOrPlate.trim().toUpperCase();
    if (MOCK_VEHICLES.some((v) => v.id !== id && v.codeOrPlate === code)) fail("Biển số hoặc mã này đã có");
    const now = new Date().toISOString();
    const values = { ...input, codeOrPlate: code, updatedAt: now };
    if (!id) return void MOCK_VEHICLES.push({ ...values, id: crypto.randomUUID(), status: "AVAILABLE", createdAt: now });
    Object.assign(MOCK_VEHICLES.find((v) => v.id === id) ?? fail("Không tìm thấy phương tiện"), values);
  },

  async remove(id: string) {
    if (!mock) return void (await vehiclesApi.remove(id));
    const index = MOCK_VEHICLES.findIndex((v) => v.id === id);
    if (index < 0) fail("Không tìm thấy phương tiện");
    const used = (await tripService.list()).some((trip) => trip.vehicle.id === id);
    if (used || MOCK_VEHICLES[index].status === "IN_USE") fail("Phương tiện đã gắn với chuyến nên không xóa được");
    MOCK_VEHICLES.splice(index, 1);
  },
};
