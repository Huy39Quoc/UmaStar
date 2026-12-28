"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { StaffShell } from "@/components/layout/staff-shell";
import { FullPageLoading } from "@/components/ui/loading";
import type { AppShellProps } from "@/interfaces/app-shell";
import { authService } from "@/services";
import { useAuthStore } from "@/stores";

export function AppShell({ children }: AppShellProps) {
  const router = useRouter();
  const role = useAuthStore((s) => s.user?.role);
  const [loggingOut, setLoggingOut] = useState(false);

  // Khách hàng có khu riêng ở `/my`; đăng nhập xong hoặc mở nhầm màn nhân viên thì đưa về đó.
  const customer = role === "CUSTOMER";
  useEffect(() => {
    if (customer) router.replace("/my");
  }, [customer, router]);

  async function handleLogout() {
    setLoggingOut(true);
    try {
      await authService.logout();
      router.replace("/login");
    } finally {
      setLoggingOut(false);
    }
  }

  if (customer) return <FullPageLoading />;
  return (
    <StaffShell onLogout={handleLogout} loggingOut={loggingOut}>
      {children}
    </StaffShell>
  );
}
