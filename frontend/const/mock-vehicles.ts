import type { Vehicle } from "@/types/domain";

/** Dữ liệu mẫu phương tiện chuyên dụng (Prototype / Mock). */
export const MOCK_VEHICLES: Vehicle[] = [
  {
    id: "44444444-4444-4444-8444-444444444401",
    vehicleType: "HORSE_TRUCK",
    codeOrPlate: "51D-882.41",
    capacityHorses: 6,
    carrierName: "UmaStar Fleet VN",
    status: "IN_USE",
    createdAt: "2026-10-05T03:00:00Z",
    updatedAt: "2026-12-01T06:00:00Z",
  },
  {
    id: "44444444-4444-4444-8444-444444444402",
    vehicleType: "HORSE_TRUCK",
    codeOrPlate: "29H-409.12",
    capacityHorses: 4,
    carrierName: "UmaStar Fleet VN",
    status: "AVAILABLE",
    createdAt: "2026-10-08T03:00:00Z",
    updatedAt: "2026-11-28T10:00:00Z",
  },
  {
    id: "44444444-4444-4444-8444-444444444403",
    vehicleType: "AIR_STALL",
    codeOrPlate: "STALL-EK-09A",
    capacityHorses: 3,
    carrierName: "Emirates SkyCargo",
    status: "AVAILABLE",
    createdAt: "2026-10-12T03:00:00Z",
    updatedAt: "2026-11-29T12:00:00Z",
  },
  {
    id: "44444444-4444-4444-8444-444444444404",
    vehicleType: "CRATE",
    codeOrPlate: "CRATE-AF-214",
    capacityHorses: 2,
    carrierName: "Air France Cargo",
    status: "MAINTENANCE",
    createdAt: "2026-10-15T03:00:00Z",
    updatedAt: "2026-11-30T15:00:00Z",
  },
];
