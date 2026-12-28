"use client";

import { useRouter } from "next/navigation";
import { LoadState } from "@/components/ui/load-state";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { formatDateTime } from "@/lib/format";
import { managerService } from "@/services";
import { useAuthStore } from "@/stores";
import { toast } from "@/stores/toast-store";
import type { Notification } from "@/types/manager";

export default function NotificationsPage() {
  const router = useRouter();
  const role = useAuthStore((s) => s.user?.role);
  const { data, error, reload } = useAsync(managerService.notifications, "notifications");
  const unread = data?.filter((item) => !item.read).length ?? 0;

  async function mark(action: () => Promise<void>) {
    try {
      await action();
      reload();
    } catch (cause) {
      toast.error("Không cập nhật được", cause instanceof Error ? cause.message : undefined);
    }
  }

  async function open(item: Notification) {
    if (!item.read) await mark(() => managerService.readNotification(item.id));
    if (item.orderId && role === "LOGISTICS_MANAGER") router.push(`/orders/${item.orderId}`);
    if (item.orderId && role === "TRANSPORT_SPECIALIST") router.push(`/documents/${item.orderId}`);
    if (item.orderId && role === "FLEET_COORDINATOR") router.push(`/planning/${item.orderId}`);
  }

  return (
    <div className={ui.PAGE}>
      <StaffHeader
        title="Trung tâm thông báo"
        description="Các thông báo mới nhất dành cho bạn. Chọn một thông báo để mở đơn hoặc chuyến liên quan."
      >
        <button type="button" className={ui.HEADER_BUTTON_PRIMARY} onClick={() => void mark(managerService.readAllNotifications)}>
          Đánh dấu tất cả đã đọc
        </button>
      </StaffHeader>

      {!data && <LoadState error={error} onRetry={reload} />}
      {data && (
        <section className="max-w-[900px] rounded-[15px] border bg-muted p-[17px]">
          <h2 className="px-3 pb-2 text-sm font-semibold">Thông báo ({unread} chưa đọc)</h2>
          {data.length === 0 && <p className="px-3 text-sm text-muted-foreground">Bạn chưa có thông báo nào.</p>}
          <ul>
            {data.map((item) => (
              <li key={item.id}>
                <button type="button" onClick={() => void open(item)} className="w-full space-y-1.5 rounded-lg px-3 py-4 text-left hover:bg-uma-white/50">
                  <span className="flex max-w-[330px] flex-wrap items-center justify-between gap-2">
                    <span className="text-xs font-semibold">{item.title}</span>
                    <StatusBadge dot label={item.read ? "Đã đọc" : "Chưa đọc"} tone={item.read ? "neutral" : "info"} />
                  </span>
                  <span className="block max-w-[330px] text-xs leading-[17px] text-muted-foreground">{item.message}</span>
                  <span className="block text-xs text-muted-foreground">{formatDateTime(item.createdAt)}</span>
                </button>
              </li>
            ))}
          </ul>
        </section>
      )}
    </div>
  );
}
