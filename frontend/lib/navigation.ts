import type { Role } from "@/types/domain";

export interface NavItem {
  label: string;
  href: string;
  icon:
    | "layout-dashboard"
    | "clipboard-list"
    | "file-check"
    | "truck"
    | "route"
    | "shield-check"
    | "users"
    | "globe"
    | "user-circle";
  badge?: string;
  roles: Role[];
}

export const APP_NAVIGATION: NavItem[] = [
  {
    label: "Tổng quan",
    href: "/dashboard",
    icon: "layout-dashboard",
    roles: [
      "LOGISTICS_MANAGER",
      "TRANSPORT_SPECIALIST",
      "FLEET_COORDINATOR",
      "DRIVER",
      "ESCORT",
      "CUSTOMER",
    ],
  },
  {
    label: "Đơn vận chuyển",
    href: "/orders",
    icon: "clipboard-list",
    roles: ["LOGISTICS_MANAGER", "CUSTOMER"],
  },
  {
    label: "Hồ sơ & Kiểm dịch",
    href: "/regulations",
    icon: "file-check",
    roles: ["TRANSPORT_SPECIALIST", "LOGISTICS_MANAGER", "CUSTOMER"],
  },
  {
    label: "Điều phối & Lộ trình",
    href: "/trips",
    icon: "route",
    roles: ["FLEET_COORDINATOR", "DRIVER", "ESCORT"],
  },
  {
    label: "Phương tiện",
    href: "/vehicles",
    icon: "truck",
    roles: ["FLEET_COORDINATOR", "LOGISTICS_MANAGER"],
  },
  {
    label: "Quốc gia & Thành phố",
    href: "/locations",
    icon: "globe",
    roles: ["LOGISTICS_MANAGER"],
  },
  {
    label: "Nhân sự & Tài khoản",
    href: "/users",
    icon: "users",
    roles: ["LOGISTICS_MANAGER"],
  },
  {
    label: "Hồ sơ cá nhân",
    href: "/profile",
    icon: "user-circle",
    roles: [
      "LOGISTICS_MANAGER",
      "TRANSPORT_SPECIALIST",
      "FLEET_COORDINATOR",
      "DRIVER",
      "ESCORT",
      "CUSTOMER",
    ],
  },
];

export function getNavForRole(role: Role | undefined | null): NavItem[] {
  if (!role) return [];
  return APP_NAVIGATION.filter((item) => item.roles.includes(role));
}
