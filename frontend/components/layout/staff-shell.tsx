"use client";

import { Fragment, useEffect, useRef, useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { LogOut, Menu, X } from "lucide-react";
import { HeaderActions } from "@/components/layout/header-actions";
import { NavIcon } from "@/components/layout/nav-icon";
import { useSpecialistBadges } from "@/hooks/use-specialist-badges";
import type { ShellProps } from "@/interfaces/app-shell";
import { ROLE_SHORT, ROLE_TAGLINES } from "@/lib/format";
import { getNavForRole } from "@/lib/navigation";
import { cn } from "@/lib/utils";
import { useAuthStore } from "@/stores";

/** Khung cho Manager, Chuyên viên và Điều phối: một tấm ivory trên nền ảnh, sidebar sáng. */
export function StaffShell({ children, onLogout, loggingOut }: ShellProps) {
  const pathname = usePathname();
  const user = useAuthStore((s) => s.user);
  const [open, setOpen] = useState(false);

  const items = getNavForRole(user?.role);
  const badges = useSpecialistBadges(pathname);
  const mainRef = useRef<HTMLElement>(null);

  // Vùng nội dung tự cuộn nên Next không đưa về đầu trang giúp khi đổi màn.
  useEffect(() => {
    mainRef.current?.scrollTo(0, 0);
  }, [pathname]);

  return (
    <div className="uma-backdrop min-h-screen text-foreground lg:h-dvh lg:overflow-hidden lg:px-[43px] lg:pb-12 lg:pt-10 print:h-auto! print:overflow-visible!">
      <div className="uma-glass relative flex min-h-screen flex-col overflow-hidden border border-[var(--glass-border)] lg:h-full lg:min-h-0 lg:flex-row lg:rounded-[24px] print:h-auto! print:overflow-visible!">
        <aside className="flex shrink-0 flex-col bg-sidebar text-sidebar-foreground lg:w-[var(--sidebar-width)] lg:overflow-y-auto lg:[scrollbar-width:thin]">
          <div className="flex items-start justify-between px-7 pb-4 pt-5 lg:pb-5 lg:pt-7">
            <Link href="/dashboard">
              <span className="block font-display text-[30px] font-semibold leading-[38px]">UmaStar</span>
              {user && <span className="block text-sm text-sidebar-muted">{ROLE_TAGLINES[user.role]}</span>}
            </Link>
            <button
              type="button"
              onClick={() => setOpen((v) => !v)}
              aria-label={open ? "Đóng menu" : "Mở menu"}
              aria-expanded={open}
              className="flex h-11 w-11 items-center justify-center rounded-lg lg:hidden"
            >
              {open ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
            </button>
          </div>

          <div className={cn("flex-1 flex-col justify-between lg:flex", open ? "flex" : "hidden")}>
            <nav aria-label="Menu điều hướng" className="space-y-0.5 px-3">
              {items.map((item, index) => {
                const active = pathname === item.href || pathname.startsWith(`${item.href}/`);
                return (
                  <Fragment key={item.href}>
                    {item.group && item.group !== items[index - 1]?.group && (
                      <p className={cn("pb-1.5 pl-4 text-xs font-semibold uppercase tracking-wide text-sidebar-muted", index > 0 && "pt-5 lg:pt-3")}>
                        {item.group}
                      </p>
                    )}
                    <Link
                      href={item.href}
                      onClick={() => setOpen(false)}
                      aria-current={active ? "page" : undefined}
                      className={cn(
                        "flex min-h-[40px] items-center gap-2 rounded-[10px] border px-3 text-sm lg:min-h-9",
                        active
                          ? "border-[var(--glass-border)] bg-uma-white/60 font-semibold"
                          : "border-transparent hover:bg-uma-white/40",
                      )}
                    >
                      <NavIcon name={item.icon} />
                      <span className="truncate">{item.label}</span>
                      {badges[item.href] !== undefined && (
                        <span className="-mr-2 ml-auto rounded-full bg-muted px-1 font-mono text-[11px] font-semibold tabular-nums">
                          {String(badges[item.href]).padStart(2, "0")}
                        </span>
                      )}
                    </Link>
                  </Fragment>
                );
              })}
            </nav>

            <div className="space-y-1 px-3 py-5 lg:py-2.5">
              {user && (
                <Link href="/profile" className="block rounded-[10px] px-3 py-2.5">
                  <span className="block truncate text-[15px] font-semibold">{user.fullName}</span>
                  <span className="block truncate text-[13px] text-sidebar-muted">{ROLE_SHORT[user.role]}</span>
                </Link>
              )}
              <button
                type="button"
                onClick={onLogout}
                disabled={loggingOut}
                className="flex min-h-[40px] w-full items-center gap-2 rounded-[10px] px-3 text-sm font-medium text-sidebar-muted hover:bg-uma-white/40 disabled:opacity-50"
              >
                <LogOut className="h-[18px] w-[18px]" aria-hidden="true" />
                Đăng xuất
              </button>
            </div>
          </div>
        </aside>

        <main ref={mainRef} className="min-w-0 flex-1 p-4 sm:p-6 lg:overflow-y-auto lg:[scrollbar-width:thin] lg:px-6 lg:py-9 lg:pr-11 print:overflow-visible!">
          {pathname === "/dashboard" && <HeaderActions />}
          {children}
        </main>
      </div>
    </div>
  );
}
