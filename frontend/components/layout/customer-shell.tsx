"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { LogOut } from "lucide-react";
import type { ShellProps } from "@/interfaces/app-shell";
import { getNavForRole } from "@/lib/navigation";
import { cn } from "@/lib/utils";
import { useAuthStore } from "@/stores";

/** Khung cho khách hàng: dải ảnh đàn ngựa với menu ngang, nội dung một cột. */
export function CustomerShell({ children, onLogout, loggingOut }: ShellProps) {
  const pathname = usePathname();
  const user = useAuthStore((s) => s.user);

  return (
    <div className="min-h-screen bg-background text-foreground">
      <header className="uma-backdrop text-uma-ivory">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-5 py-5">
          <Link href="/dashboard" className="font-display text-2xl font-semibold">
            UmaStar
          </Link>
          <nav aria-label="Menu điều hướng" className="flex flex-wrap gap-x-6">
            {getNavForRole(user?.role).map((item) => {
              const active = pathname === item.href || pathname.startsWith(`${item.href}/`);
              return (
                <Link
                  key={item.href}
                  href={item.href}
                  aria-current={active ? "page" : undefined}
                  className={cn(
                    "flex min-h-[44px] items-center text-sm",
                    active ? "font-semibold text-uma-champagne" : "opacity-85 hover:opacity-100",
                  )}
                >
                  {item.label}
                </Link>
              );
            })}
          </nav>
          <button
            type="button"
            onClick={onLogout}
            disabled={loggingOut}
            className="flex min-h-[44px] items-center gap-2 text-sm disabled:opacity-50"
          >
            <LogOut className="h-4 w-4" aria-hidden="true" />
            Đăng xuất
          </button>
        </div>
        <div className="h-24" />
      </header>
      <main className="mx-auto max-w-5xl px-5 py-10">{children}</main>
    </div>
  );
}
