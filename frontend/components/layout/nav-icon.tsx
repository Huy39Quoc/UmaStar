import {
  AlertTriangle,
  Bell,
  ChartColumn,
  ClipboardList,
  FileCheck,
  Globe,
  LayoutDashboard,
  PawPrint,
  Route,
  Truck,
  UserCircle,
  Users,
  type LucideIcon,
} from "lucide-react";
import type { NavIconProps } from "@/interfaces/app-shell";
import type { NavItem } from "@/lib/navigation";

const ICONS: Record<NavItem["icon"], LucideIcon> = {
  "layout-dashboard": LayoutDashboard,
  "chart-column": ChartColumn,
  "clipboard-list": ClipboardList,
  "alert-triangle": AlertTriangle,
  "file-check": FileCheck,
  truck: Truck,
  route: Route,
  users: Users,
  globe: Globe,
  "paw-print": PawPrint,
  bell: Bell,
  "user-circle": UserCircle,
};

export function NavIcon({ name }: NavIconProps) {
  const Icon = ICONS[name];
  return <Icon className="h-4 w-4 shrink-0" aria-hidden="true" />;
}
