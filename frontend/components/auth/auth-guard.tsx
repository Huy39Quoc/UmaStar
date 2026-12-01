"use client";

import { useEffect, type ReactNode } from "react";
import { useRouter } from "next/navigation";
import { useAuthStore } from "@/lib/stores/auth-store";
import type { Role } from "@/types/domain";
import { FullPageLoading } from "@/components/ui/loading";

export interface AuthGuardProps {
  children: ReactNode;
  allowedRoles?: Role[];
}

export function AuthGuard({ children, allowedRoles }: AuthGuardProps) {
  const router = useRouter();
  const hasHydrated = useAuthStore((s) => s.hasHydrated);
  const accessToken = useAuthStore((s) => s.accessToken);
  const refreshToken = useAuthStore((s) => s.refreshToken);
  const user = useAuthStore((s) => s.user);

  const isAuthenticated = Boolean(user && (accessToken || refreshToken));
  const hasPermission =
    !allowedRoles || (user ? allowedRoles.includes(user.role) : false);

  useEffect(() => {
    if (!hasHydrated) return;

    if (!isAuthenticated) {
      router.replace("/login");
      return;
    }

    if (!hasPermission) {
      router.replace("/dashboard");
    }
  }, [hasHydrated, isAuthenticated, hasPermission, router]);

  if (!hasHydrated || !isAuthenticated || !hasPermission) {
    return <FullPageLoading label="Đang xác thực phiên làm việc..." />;
  }

  return <>{children}</>;
}
