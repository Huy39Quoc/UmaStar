import type { Role } from "@/types/domain";

export interface NavItem {
  label: string;
  href: string;
  icon:
    | "layout-dashboard"
    | "chart-column"
    | "clipboard-list"
    | "alert-triangle"
    | "file-check"
    | "truck"
    | "route"
    | "users"
    | "globe"
    | "paw-print"
    | "bell"
    | "user-circle";
  group?: string;
  badge?: string;
  roles: Role[];
}

/** Menu theo sidebar Figma. Tài xế và Nhân viên đi kèm dùng ứng dụng di động riêng nên chỉ có hồ sơ. */
/** Menu theo sidebar Figma. Thông báo và hồ sơ của Manager nằm ở góc phải. Tài xế và Nhân viên đi kèm dùng ứng dụng di động. */
export const APP_NAVIGATION: NavItem[] = [
  {
    label: "Tổng quan",
    href: "/dashboard",
    icon: "layout-dashboard",
    group: "Điều hành",
    roles: ["LOGISTICS_MANAGER", "TRANSPORT_SPECIALIST", "FLEET_COORDINATOR"],
  },
  {
    label: "Trang chủ",
    href: "/dashboard",
    icon: "layout-dashboard",
    roles: ["CUSTOMER"],
  },
  {
    label: "Báo cáo tài chính",
    href: "/reports",
    icon: "chart-column",
    group: "Điều hành",
    roles: ["LOGISTICS_MANAGER"],
  },
  {
    label: "Đơn vận chuyển",
    href: "/orders",
    icon: "clipboard-list",
    group: "Điều hành",
    roles: ["LOGISTICS_MANAGER"],
  },
  {
    label: "Chuyến của tôi",
    href: "/orders",
    icon: "clipboard-list",
    roles: ["CUSTOMER"],
  },
  {
    label: "Đơn chờ lập chuyến",
    href: "/planning",
    icon: "clipboard-list",
    group: "Điều hành",
    roles: ["FLEET_COORDINATOR"],
  },
  {
    label: "Chuyến vận chuyển",
    href: "/trips",
    icon: "route",
    group: "Điều hành",
    roles: ["FLEET_COORDINATOR"],
  },
  {
    label: "Sự cố & đổi tuyến",
    href: "/incidents",
    icon: "alert-triangle",
    group: "Điều hành",
    roles: ["LOGISTICS_MANAGER", "FLEET_COORDINATOR"],
  },
  {
    label: "Hồ sơ kiểm dịch",
    href: "/documents",
    icon: "file-check",
    group: "Hồ sơ & nguồn lực",
    roles: ["LOGISTICS_MANAGER"],
  },
  {
    label: "Hồ sơ & Kiểm dịch",
    href: "/documents",
    icon: "file-check",
    group: "Pháp lý & kiểm dịch",
    roles: ["TRANSPORT_SPECIALIST"],
  },
  {
    label: "Hồ sơ pháp lý",
    href: "/documents",
    icon: "file-check",
    roles: ["CUSTOMER"],
  },
  {
    label: "Quy định Quốc gia",
    href: "/regulations",
    icon: "globe",
    group: "Pháp lý & kiểm dịch",
    roles: ["TRANSPORT_SPECIALIST"],
  },
  {
    label: "Chuồng ngựa",
    href: "/horses",
    icon: "paw-print",
    roles: ["CUSTOMER"],
  },
  {
    label: "Hồ sơ Ngựa đua",
    href: "/horses",
    icon: "paw-print",
    group: "Pháp lý & kiểm dịch",
    roles: ["TRANSPORT_SPECIALIST"],
  },
  {
    label: "Phương tiện",
    href: "/vehicles",
    icon: "truck",
    group: "Hồ sơ & nguồn lực",
    roles: ["LOGISTICS_MANAGER", "FLEET_COORDINATOR"],
  },
  {
    label: "Quốc gia & thành phố",
    href: "/locations",
    icon: "globe",
    group: "Quản trị",
    roles: ["LOGISTICS_MANAGER"],
  },
  {
    label: "Nhân sự & tài khoản",
    href: "/users",
    icon: "users",
    group: "Quản trị",
    roles: ["LOGISTICS_MANAGER"],
  },
  {
    label: "Hồ sơ cá nhân",
    href: "/profile",
    icon: "user-circle",
    group: "Tài khoản",
    roles: ["TRANSPORT_SPECIALIST", "FLEET_COORDINATOR", "CUSTOMER", "DRIVER", "ESCORT"],
  },
];

export function getNavForRole(role: Role | undefined | null): NavItem[] {
  if (!role) return [];
  return APP_NAVIGATION.filter((item) => item.roles.includes(role));
}
