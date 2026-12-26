"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { CustomerShell } from "@/components/layout/customer-shell";
import { StaffShell } from "@/components/layout/staff-shell";
import type { AppShellProps } from "@/interfaces/app-shell";
import { authService } from "@/services";
import { useAuthStore } from "@/stores";

export function AppShell({ children }: AppShellProps) {
  const router = useRouter();
  const role = useAuthStore((s) => s.user?.role);
  const [loggingOut, setLoggingOut] = useState(false);

  async function handleLogout() {
    setLoggingOut(true);
    try {
      await authService.logout();
      router.replace("/login");
    } finally {
      setLoggingOut(false);
    }
  }

  const Shell = role === "CUSTOMER" ? CustomerShell : StaffShell;
  return (
    <Shell onLogout={handleLogout} loggingOut={loggingOut}>
      {children}
    </Shell>
  );
}
