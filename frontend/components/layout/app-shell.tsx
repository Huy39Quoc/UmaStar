"use client";

import { useState, type ReactNode } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import {
  ClipboardList,
  FileCheck,
  Globe,
  LayoutDashboard,
  LogOut,
  Menu,
  Route as RouteIcon,
  ShieldCheck,
  Truck,
  UserCircle,
  Users,
  X,
} from "lucide-react";
import { authApi } from "@/lib/api/auth";
import { ROLE_LABELS } from "@/lib/format";
import { getNavForRole, type NavItem } from "@/lib/navigation";
import { useAuthStore } from "@/lib/stores/auth-store";
import { cn } from "@/lib/utils";
import { Button } from "@/components/ui/button";

function NavIcon({ name }: { name: NavItem["icon"] }) {
  const cls = "h-4 w-4 shrink-0";
  switch (name) {
    case "layout-dashboard":
      return <LayoutDashboard className={cls} aria-hidden="true" />;
    case "clipboard-list":
      return <ClipboardList className={cls} aria-hidden="true" />;
    case "file-check":
      return <FileCheck className={cls} aria-hidden="true" />;
    case "truck":
      return <Truck className={cls} aria-hidden="true" />;
    case "route":
      return <RouteIcon className={cls} aria-hidden="true" />;
    case "shield-check":
      return <ShieldCheck className={cls} aria-hidden="true" />;
    case "users":
      return <Users className={cls} aria-hidden="true" />;
    case "globe":
      return <Globe className={cls} aria-hidden="true" />;
    case "user-circle":
      return <UserCircle className={cls} aria-hidden="true" />;
  }
}

export function AppShell({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const user = useAuthStore((s) => s.user);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [loggingOut, setLoggingOut] = useState(false);

  const navItems = getNavForRole(user?.role);

  async function handleLogout() {
    setLoggingOut(true);
    try {
      await authApi.logout();
      router.replace("/login");
    } finally {
      setLoggingOut(false);
    }
  }

  const sidebarContent = (
    <div className="flex h-full flex-col justify-between bg-sidebar text-sidebar-foreground">
      <div>
        <div className="flex h-16 items-center justify-between border-b border-sidebar-border px-5">
          <Link href="/dashboard" className="flex items-center gap-2.5">
            <span className="inline-block h-2 w-2 rounded-full bg-accent" />
            <span className="font-display text-xl font-semibold tracking-tight text-sidebar-foreground">
              UmaStar
            </span>
          </Link>
          <button
            type="button"
            onClick={() => setMobileOpen(false)}
            aria-label="Đóng menu"
            className="flex h-11 w-11 items-center justify-center rounded-lg text-sidebar-muted hover:text-sidebar-foreground lg:hidden"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <nav aria-label="Menu điều hướng" className="p-3 space-y-1">
          {navItems.map((item) => {
            const active =
              pathname === item.href || pathname.startsWith(`${item.href}/`);
            return (
              <Link
                key={item.href}
                href={item.href}
                onClick={() => setMobileOpen(false)}
                className={cn(
                  "flex min-h-[44px] items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors",
                  active
                    ? "bg-white/10 text-sidebar-foreground border-l-2 border-accent"
                    : "text-sidebar-muted hover:bg-white/5 hover:text-sidebar-foreground",
                )}
              >
                <NavIcon name={item.icon} />
                <span className="truncate">{item.label}</span>
              </Link>
            );
          })}
        </nav>
      </div>

      <div className="border-t border-sidebar-border p-4 space-y-3">
        {user && (
          <div className="rounded-lg bg-white/5 px-3 py-2.5">
            <p className="truncate text-sm font-medium text-sidebar-foreground">
              {user.fullName}
            </p>
            <p className="truncate text-xs text-sidebar-muted">
              {ROLE_LABELS[user.role]}
            </p>
          </div>
        )}
        <Button
          variant="outline"
          size="md"
          loading={loggingOut}
          onClick={handleLogout}
          className="w-full justify-start border-sidebar-border text-sidebar-foreground hover:bg-white/10"
        >
          <LogOut className="h-4 w-4" aria-hidden="true" />
          <span>Đăng xuất</span>
        </Button>
      </div>
    </div>
  );

  return (
    <div className="flex min-h-screen bg-background text-foreground">
      {/* Desktop Sidebar (248px per DESIGN.md) */}
      <aside className="hidden lg:block lg:w-[248px] lg:shrink-0 border-r border-sidebar-border">
        <div className="sticky top-0 h-screen">{sidebarContent}</div>
      </aside>

      {/* Mobile Drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div
            className="fixed inset-0 bg-black/50"
            onClick={() => setMobileOpen(false)}
            aria-hidden="true"
          />
          <aside className="relative z-10 w-[264px] max-w-[85vw] h-full">
            {sidebarContent}
          </aside>
        </div>
      )}

      {/* Main Column */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-30 flex h-16 items-center justify-between border-b border-border bg-card/95 px-4 backdrop-blur-sm sm:px-6 lg:px-8">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setMobileOpen(true)}
              aria-label="Mở menu điều hướng"
              className="flex h-11 w-11 items-center justify-center rounded-lg border border-border text-foreground hover:bg-muted lg:hidden"
            >
              <Menu className="h-5 w-5" />
            </button>
            <div className="hidden sm:block">
              <p className="text-xs font-medium uppercase tracking-wider text-muted-foreground">
                UmaStar Operations
              </p>
            </div>
          </div>

          <div className="flex items-center gap-3">
            {user && (
              <Link
                href="/profile"
                className="flex items-center gap-2 rounded-lg border border-border bg-background px-3 py-1.5 text-xs font-medium hover:bg-muted transition-colors"
              >
                <span className="h-2 w-2 rounded-full bg-[var(--status-success-fg)]" />
                <span className="max-w-[160px] truncate">{user.email}</span>
              </Link>
            )}
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 lg:p-8">
          <div className="mx-auto w-full max-w-[1440px]">{children}</div>
        </main>
      </div>
    </div>
  );
}
