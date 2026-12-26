import type { ReactNode } from "react";
import type { NavItem } from "@/lib/navigation";
import type { Role } from "@/types/domain";

export interface ShellProps {
  children: ReactNode;
  onLogout: () => void;
  loggingOut: boolean;
}

export interface AppShellProps {
  children: ReactNode;
}

export interface NavIconProps {
  name: NavItem["icon"];
}

export interface AuthGuardProps {
  children: ReactNode;
  allowedRoles?: Role[];
}
