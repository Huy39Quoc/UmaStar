"use client";

import { useRouter } from "next/navigation";
import { WorkHeader } from "@/components/customer/work-header";
import { LoadState } from "@/components/ui/load-state";
import { useAsync } from "@/hooks";
import { BUTTON_OUTLINE, SHEET } from "@/lib/customer-classes";
import { READ_EVENT, readableNotice, shortTime } from "@/lib/customer-rules";
import { cn } from "@/lib/utils";
import { customerService } from "@/services";
import { toast } from "@/stores/toast-store";
import type { CustomerNotification } from "@/types/customer";

export default function CustomerNotificationsPage() {
  const router = useRouter();
  const { data, error, reload } = useAsync(customerService.notifications, "customer-notifications");

  async function mark(action: () => Promise<void>) {
    try {
      await action();
      window.dispatchEvent(new Event(READ_EVENT));
    } catch (cause) {
      toast.error("Không cập nhật được", cause instanceof Error ? cause.message : undefined);
    }
  }

  async function open(item: CustomerNotification) {
    if (!item.read) await mark(() => customerService.readNotification(item.id));
    if (item.orderId) router.push(item.type === "DOC_REQUIRED" ? `/my/documents#${item.orderId}` : `/my/orders/${item.orderId}`);
    else reload();
  }

  return (
    <div className={`${SHEET} pb-12`}>
      <WorkHeader title="Thông báo">
        {data?.some((item) => !item.read) && (
          <button type="button" onClick={() => void mark(customerService.readAllNotifications).then(reload)} className={BUTTON_OUTLINE}>
            Đánh dấu đã đọc hết
          </button>
        )}
      </WorkHeader>
      {!data && <LoadState error={error} onRetry={reload} />}
      {data && !data.length && <p className="border-t border-border py-12 text-lg text-muted-foreground">Bạn chưa có thông báo nào.</p>}
      <ul className="divide-y divide-border border-t border-border">
        {data?.map((item) => (
          <li key={item.id}>
            <button type="button" onClick={() => void open(item)} className="grid w-full cursor-pointer grid-cols-[12px_minmax(0,1fr)] gap-x-4 py-5 text-left hover:bg-foreground/[.03] sm:grid-cols-[12px_minmax(0,1fr)_auto]">
              <span className={cn("mt-2 h-2.5 w-2.5 rounded-full", !item.read && "bg-accent-text")}>{!item.read && <span className="sr-only">Chưa đọc</span>}</span>
              <span>
                <span className={cn("block text-lg leading-snug", !item.read && "font-semibold")}>{readableNotice(item.title)}</span>
                <span className="mt-1 block max-w-[65ch] text-base leading-relaxed text-muted-foreground">{readableNotice(item.message)}</span>
              </span>
              <span className="col-start-2 mt-1 text-sm tabular-nums text-muted-foreground sm:col-start-3">{shortTime(item.createdAt)}</span>
            </button>
          </li>
        ))}
      </ul>
    </div>
  );
}
