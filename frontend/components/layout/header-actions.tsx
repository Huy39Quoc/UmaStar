"use client";

import Link from "next/link";
import { useAsync } from "@/hooks";
import { managerService } from "@/services";
import { useAuthStore } from "@/stores";

/** Nút thông báo và thẻ tên ở góc phải khung. */
export function HeaderActions() {
  const user = useAuthStore((s) => s.user);
  const { data } = useAsync(managerService.notifications, `header-${user?.id}`);
  const unread = data?.filter((item) => !item.read).length ?? 0;

  return (
    <div className="mb-4 flex items-center justify-end gap-4 lg:absolute lg:right-11 lg:top-9 lg:mb-0">
      <Link
        href="/notifications"
        className="flex min-h-[36px] items-center gap-2 rounded-[10px] border border-foreground px-3 text-xs font-semibold"
      >
        <span aria-hidden="true">🔔</span>
        Thông báo
        {unread > 0 && (
          <span className="rounded-full bg-destructive px-1.5 text-destructive-foreground">{unread}</span>
        )}
      </Link>
      <Link
        href="/profile"
        className="flex min-h-[45px] min-w-[200px] items-center rounded-[13px] border border-[var(--glass-border)] bg-uma-white/50 px-6 text-[15px] font-semibold"
      >
        {user?.fullName}
      </Link>
    </div>
  );
}
