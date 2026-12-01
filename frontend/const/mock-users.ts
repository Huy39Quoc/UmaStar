import type { UserProfile, UserSummary } from "@/types/domain";

/**
 * Dữ liệu mẫu tài khoản cho môi trường chưa chạy Backend (Prototype / Mock).
 * Khớp 6 vai trò trong BE DataSeeder & AUTH_FRONTEND_GUIDE.md.
 */
export const MOCK_USERS: UserProfile[] = [
  {
    id: "11111111-1111-4111-8111-111111111101",
    fullName: "Trần Minh Quân",
    email: "manager@umastar.local",
    phone: "+84901234501",
    role: "LOGISTICS_MANAGER",
    status: "ACTIVE",
    emailVerified: true,
    lastLoginAt: "2026-12-01T08:30:00Z",
    createdAt: "2026-10-01T02:00:00Z",
  },
  {
    id: "11111111-1111-4111-8111-111111111102",
    fullName: "Nguyễn Thảo Vy",
    email: "specialist@umastar.local",
    phone: "+84901234502",
    role: "TRANSPORT_SPECIALIST",
    status: "ACTIVE",
    emailVerified: true,
    lastLoginAt: "2026-12-01T09:15:00Z",
    createdAt: "2026-10-02T03:00:00Z",
  },
  {
    id: "11111111-1111-4111-8111-111111111103",
    fullName: "Lê Hoàng Nam",
    email: "coordinator@umastar.local",
    phone: "+84901234503",
    role: "FLEET_COORDINATOR",
    status: "ACTIVE",
    emailVerified: true,
    lastLoginAt: "2026-12-01T07:45:00Z",
    createdAt: "2026-10-03T04:00:00Z",
  },
  {
    id: "11111111-1111-4111-8111-111111111104",
    fullName: "Phạm Quốc Bảo",
    email: "driver@umastar.local",
    phone: "+84901234504",
    role: "DRIVER",
    status: "ACTIVE",
    emailVerified: true,
    lastLoginAt: "2026-11-30T19:00:00Z",
    createdAt: "2026-10-05T05:00:00Z",
  },
  {
    id: "11111111-1111-4111-8111-111111111105",
    fullName: "Võ Khánh Linh",
    email: "escort@umastar.local",
    phone: "+84901234505",
    role: "ESCORT",
    status: "ACTIVE",
    emailVerified: true,
    lastLoginAt: "2026-11-30T19:05:00Z",
    createdAt: "2026-10-06T06:00:00Z",
  },
  {
    id: "11111111-1111-4111-8111-111111111106",
    fullName: "Nguyễn Văn An",
    email: "customer@umastar.local",
    phone: "+84912345678",
    role: "CUSTOMER",
    status: "ACTIVE",
    emailVerified: true,
    lastLoginAt: "2026-12-01T10:00:00Z",
    createdAt: "2026-10-10T08:00:00Z",
  },
  {
    id: "11111111-1111-4111-8111-111111111107",
    fullName: "Đặng Hữu Phước",
    email: "driver.inactive@umastar.local",
    phone: "+84901234507",
    role: "DRIVER",
    status: "INACTIVE",
    emailVerified: true,
    lastLoginAt: "2026-11-10T11:20:00Z",
    createdAt: "2026-10-11T08:00:00Z",
  },
];

export const MOCK_USER_SUMMARIES: UserSummary[] = MOCK_USERS.map((user) => ({
  id: user.id,
  fullName: user.fullName,
  email: user.email,
  role: user.role,
}));
