import Link from "next/link";
import type { OrderRowProps } from "@/interfaces/customer";
import { orderNews } from "@/lib/customer-rules";
import { formatCurrency, ORDER_STATUS_META } from "@/lib/format";
import { StatusBadge } from "@/components/ui/status-badge";

/** Một chuyến trong danh sách, đọc như bảng giờ khởi hành: ngày trước, tuyến sau. */
export function OrderRow({ order, documents }: OrderRowProps) {
  const departure = new Date(order.requestedDeparture);
  const status = ORDER_STATUS_META[order.status];

  return (
    <li>
      <Link
        href={`/my/orders/${order.id}`}
        className="group grid grid-cols-[64px_minmax(0,1fr)] items-start gap-x-5 gap-y-3 py-6 sm:grid-cols-[88px_minmax(0,1fr)_auto] sm:items-center"
      >
        <time dateTime={order.requestedDeparture} className="leading-none">
          <span className="block font-display text-[40px] leading-none tracking-[-0.03em] tabular-nums sm:text-[52px]">{departure.getDate()}</span>
          <span className="mt-1.5 block text-sm text-muted-foreground">
            Tháng {departure.getMonth() + 1}
          </span>
        </time>
        <div className="min-w-0">
          <p className="font-display text-2xl leading-tight tracking-[-0.015em] decoration-accent decoration-2 underline-offset-8 group-hover:underline sm:text-[28px]">
            {order.origin.cityName} tới {order.destination.cityName}
          </p>
          <p className="mt-1.5 text-[15px] leading-relaxed">{orderNews(order, documents)}</p>
          <p className="mt-0.5 text-sm text-muted-foreground">
            {order.orderCode}, {order.horses.map((horse) => horse.horseName).join(", ")}
          </p>
        </div>
        <div className="col-start-2 flex items-center gap-3 sm:col-start-3 sm:flex-col sm:items-end sm:gap-2">
          <StatusBadge label={status.label} tone={status.tone} className="text-[13px]" />
          {order.quotedPrice !== null && <span className="text-[15px] font-semibold tabular-nums">{formatCurrency(order.quotedPrice, order.currency ?? undefined)}</span>}
        </div>
      </Link>
    </li>
  );
}
