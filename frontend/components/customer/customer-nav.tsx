"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { Bell, FileCheck, Home, Route, UserRound, Warehouse } from "lucide-react";
import { UmaBrandMark } from "@/components/landing/uma-brand-mark";
import { useAsync } from "@/hooks";
import { WRAP } from "@/lib/customer-classes";
import { READ_EVENT } from "@/lib/customer-rules";
import { cn } from "@/lib/utils";
import { customerService } from "@/services";
import { useAuthStore } from "@/stores";

const ITEMS = [
  { href: "/my", label: "Trang chủ", icon: Home },
  { href: "/my/orders", label: "Chuyến đi", icon: Route },
  { href: "/my/documents", label: "Giấy tờ", icon: FileCheck },
  { href: "/my/horses", label: "Chuồng ngựa", icon: Warehouse },
];

const ICON_LINK = "relative flex h-11 min-w-11 items-center justify-center gap-2 rounded-[10px] text-[15px] hover:bg-foreground/10";

/** Menu trên cùng; điện thoại chuyển bốn mục chính xuống đáy màn hình. */
export function CustomerNav() {
  const pathname = usePathname();
  const name = useAuthStore((s) => s.user?.fullName);
  const { data: unread = 0, reload } = useAsync(customerService.unreadCount, `unread:${pathname}`);
  const [scrolled, setScrolled] = useState(false);
  useEffect(() => {
    const update = () => setScrolled(window.scrollY > 8);
    update();
    window.addEventListener("scroll", update, { passive: true });
    return () => window.removeEventListener("scroll", update);
  }, []);
  // Trang Thông báo báo cho menu khi vừa đánh dấu đã đọc.
  useEffect(() => {
    window.addEventListener(READ_EVENT, reload);
    return () => window.removeEventListener(READ_EVENT, reload);
  }, [reload]);
  // Trang chủ và trang một chuyến có phần mở đầu riêng tràn màn hình, menu nằm đè lên đó.
  const cinematic = pathname === "/my" || /^\/my\/orders\/(?!new$)[^/]+$/.test(pathname);
  const active = (href: string) => (href === "/my" ? pathname === href : pathname.startsWith(href));

  return (
    <>
      <header
        data-theme="cinematic"
        className={cn(
          "inset-x-0 top-0 z-20 text-foreground",
          cinematic ? "fixed" : "sticky",
        )}
      >
        {/* Cuộn xuống thì menu mang đúng phần trời của ảnh nền phía sau: cùng cỡ màn hình nên khớp liền với hai bên. */}
        <div aria-hidden="true" className={cn("absolute inset-0 -z-10 overflow-hidden transition-opacity duration-200", scrolled ? "opacity-100" : "opacity-0")}>
          <div className="uma-backdrop h-screen bg-scroll!" />
        </div>
        <div className={cn(WRAP, "flex h-[72px] items-center justify-between gap-6")}>
          <Link href="/my" className="inline-flex min-h-11 items-center gap-2.5 font-display text-[26px] leading-none tracking-[-0.03em]">
            <UmaBrandMark className="h-8 w-7 fill-none stroke-accent-text stroke-[1.35]" />
            <span>
              Uma<span className="text-accent-text">Star.</span>
            </span>
          </Link>
          <nav aria-label="Menu chính" className="hidden gap-7 md:flex">
            {ITEMS.map((item) => (
              <Link
                key={item.href}
                href={item.href}
                aria-current={active(item.href) ? "page" : undefined}
                className={cn(
                  "flex min-h-11 items-center border-b-2 text-[15px]",
                  active(item.href) ? "border-accent font-semibold" : "border-transparent text-foreground/80 hover:text-foreground",
                )}
              >
                {item.label}
              </Link>
            ))}
          </nav>
          <div className="flex items-center gap-1">
            <Link href="/my/notifications" aria-label={unread ? `Thông báo, ${unread} chưa đọc` : "Thông báo"} className={ICON_LINK}>
              <Bell className="h-5 w-5" aria-hidden="true" />
              {unread > 0 && (
                <span className="absolute right-1 top-1 grid h-[18px] min-w-[18px] place-items-center rounded-full bg-accent px-1 text-[11px] font-bold text-accent-foreground" aria-hidden="true">
                  {unread}
                </span>
              )}
            </Link>
            <Link href="/my/account" aria-label="Tài khoản" className={cn(ICON_LINK, "lg:px-3")}>
              <UserRound className="h-5 w-5" aria-hidden="true" />
              <span className="hidden max-w-40 truncate lg:block">{name}</span>
            </Link>
          </div>
        </div>
      </header>
      <nav aria-label="Menu chính trên điện thoại" className="fixed inset-x-0 bottom-0 z-30 grid grid-cols-4 border-t border-border bg-background pb-[env(safe-area-inset-bottom)] md:hidden">
        {ITEMS.map((item) => (
          <Link
            key={item.href}
            href={item.href}
            aria-current={active(item.href) ? "page" : undefined}
            className={cn("flex min-h-[60px] flex-col items-center justify-center gap-1 text-xs", active(item.href) ? "font-semibold" : "text-muted-foreground")}
          >
            <item.icon className={cn("h-5 w-5", active(item.href) && "text-accent-text")} aria-hidden="true" />
            {item.label}
          </Link>
        ))}
      </nav>
    </>
  );
}
