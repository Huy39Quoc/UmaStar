import Link from "next/link";
import { ArrowLeft } from "lucide-react";
import { FactList } from "@/components/customer/fact-list";
import { JourneyLine } from "@/components/customer/journey-line";
import { OrbitBackdrop } from "@/components/customer/orbit-backdrop";
import { StatusBadge } from "@/components/ui/status-badge";
import type { OrderHeroProps } from "@/interfaces/customer";
import { WRAP } from "@/lib/customer-classes";
import { orderNews, routeJourney, shortTime, stageJourney } from "@/lib/customer-rules";
import { formatCurrency, formatDateTime, ORDER_STATUS_META } from "@/lib/format";

/** Mở đầu trang một chuyến: tuyến, đường đi và các con số chính. */
export function OrderHero({ dossier: { order, documents, trips } }: OrderHeroProps) {
  const started = trips.some((trip) => trip.status !== "PLANNED");
  const route = started ? routeJourney(trips) : null;
  const status = ORDER_STATUS_META[order.status];
  const running = order.status === "IN_TRANSIT";
  const closed = order.status === "REJECTED" || order.status === "CANCELLED";

  return (
    <section data-theme="cinematic" className="my-night relative isolate overflow-hidden text-foreground">
      <OrbitBackdrop />
      <div className={`${WRAP} relative pb-9 pt-24`}>
        <Link href="/my/orders" className="inline-flex min-h-11 items-center gap-2 text-[15px] text-accent hover:text-foreground">
          <ArrowLeft className="h-4 w-4" aria-hidden="true" />
          Tất cả chuyến đi
        </Link>
        <h1 className="mt-3 font-display text-[42px] leading-[1.04] tracking-[-0.025em] sm:text-[64px]">
          {order.origin.cityName}
          <em className="block text-accent">tới {order.destination.cityName}.</em>
        </h1>
        <div className="mt-5 flex flex-wrap items-center gap-x-4 gap-y-2">
          <StatusBadge label={status.label} tone={status.tone} className="text-sm" />
          <p className="text-[17px] leading-relaxed text-foreground/90">{orderNews(order, documents)}</p>
        </div>
        <div className="mt-8 space-y-6">
          {!closed && <JourneyLine journey={route ?? stageJourney(order.status)} labelled={!route} />}
          <FactList
            items={
              running && route
                ? [
                    { label: "Điểm kế tiếp", value: route.nodes.find((node) => !node.done)?.label ?? "—" },
                    { label: "Dự kiến tới nơi", value: shortTime(route.nodes.at(-1)?.detail) },
                    { label: "Báo giá", value: formatCurrency(order.quotedPrice, order.currency ?? undefined) },
                    { label: "Mã đơn", value: order.orderCode },
                  ]
                : [
                    { label: "Khởi hành", value: formatDateTime(order.requestedDeparture) },
                    { label: "Dự kiến tới nơi", value: formatDateTime(order.requestedArrival) },
                    { label: "Báo giá", value: order.quotedPrice === null ? "Chưa có" : formatCurrency(order.quotedPrice, order.currency ?? undefined) },
                    { label: "Mã đơn", value: order.orderCode },
                  ]
            }
          />
        </div>
      </div>
    </section>
  );
}
