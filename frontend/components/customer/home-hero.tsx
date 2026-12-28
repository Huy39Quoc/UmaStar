"use client";

import Link from "next/link";
import { CloudinaryVideo } from "@/components/landing/cloudinary-video";
import { FactList } from "@/components/customer/fact-list";
import { JourneyLine } from "@/components/customer/journey-line";
import { useAsync, useReducedMotion } from "@/hooks";
import type { CustomerOverview } from "@/types/customer";
import { BUTTON_OUTLINE, BUTTON_PRIMARY, WRAP } from "@/lib/customer-classes";
import { daysUntil, horseCountText, isActive, orderNews, routeJourney, shortTime, stageJourney } from "@/lib/customer-rules";
import { APP_CONFIG } from "@/lib/config";
import { formatDate, HORSE_CONDITION_META } from "@/lib/format";
import { customerService } from "@/services";

const IMPORTANCE = ["IN_TRANSIT", "DELIVERED", "READY", "DOC_PROCESSING", "APPROVED", "PENDING"];

/** Mở đầu trang chủ: chuyến đáng quan tâm nhất lúc này, trên thước phim của trang giới thiệu. */
export function HomeHero({ orders, horses, documents }: CustomerOverview) {
  const reducedMotion = useReducedMotion();
  const order = orders
    .filter((item) => isActive(item.status))
    .sort((a, b) => IMPORTANCE.indexOf(a.status) - IMPORTANCE.indexOf(b.status) || a.requestedDeparture.localeCompare(b.requestedDeparture))[0];
  const running = order?.status === "IN_TRANSIT";
  const live = useAsync(async () => (running ? customerService.dossier(order.id) : null), `hero:${running ? order.id : ""}`);
  const route = live.data?.trips.length ? routeJourney(live.data.trips) : null;
  const next = route?.nodes.find((node) => !node.done);
  const health = live.data?.health[0];
  const city = order?.destination.cityName;
  const count = order?.horseCount === 1 ? order.horses[0].horseName : `${horseCountText(order?.horseCount ?? 0)} của bạn`;
  const days = order ? daysUntil(order.requestedDeparture) : 0;

  const [lead, tail] = !order
    ? horses.length
      ? ["Ngựa của bạn", "sẽ đi đâu tiếp theo?"]
      : ["Chào mừng bạn.", "Bắt đầu từ chú ngựa đầu tiên."]
    : running
      ? [count, `đang tới ${city}.`]
      : order.status === "DELIVERED"
        ? [count, `đã tới ${city}.`]
        : [days > 0 ? `Còn ${days} ngày` : "Sắp tới giờ", `tới chuyến đi ${city}.`];

  return (
    <section data-theme="cinematic" className="relative isolate flex min-h-[min(100svh,880px)] flex-col justify-end overflow-hidden bg-background text-foreground">
      <CloudinaryVideo url={APP_CONFIG.heroVideoUrl} autoPlay={!reducedMotion} className="absolute inset-0 -z-10 h-full w-full object-cover" />
      <div aria-hidden="true" className="my-hero-shade absolute inset-0 -z-10" />
      <div className={`${WRAP} pb-8 pt-28 sm:pb-10`}>
        <h1 className="max-w-[17ch] text-balance font-display text-[42px] leading-[1.04] tracking-[-0.025em] sm:text-[64px] lg:text-[76px]">
          {lead}
          <em className="block text-accent">{tail}</em>
        </h1>
        {order && !running && <p className="mt-5 max-w-[46ch] text-[17px] leading-relaxed text-foreground/90">{orderNews(order, documents[order.id])}</p>}
        <div className="mt-7 flex flex-wrap gap-3">
          {order && (
            <Link href={`/my/orders/${order.id}`} className={BUTTON_PRIMARY}>
              {running ? "Theo dõi chuyến đi" : "Xem chuyến đi"}
            </Link>
          )}
          {horses.length ? (
            <Link href="/my/orders/new" className={order ? BUTTON_OUTLINE : BUTTON_PRIMARY}>
              Đặt chuyến mới
            </Link>
          ) : (
            <Link href="/my/horses" className={BUTTON_PRIMARY}>
              Đăng ký ngựa
            </Link>
          )}
        </div>
        {order && (
          <div className="mt-8 space-y-6">
            {/* Giữ chỗ khi đang tải để nội dung không nhảy. */}
            {running && !route ? <div className="h-[165px] sm:h-[195px]" /> : <JourneyLine journey={route ?? stageJourney(order.status)} labelled={!route} />}
            {running && (
              <FactList
                items={[
                  { label: "Mốc gần nhất", value: route?.nodes.findLast((node) => node.done)?.label ?? "—" },
                  { label: "Điểm kế tiếp", value: next?.label ?? "—" },
                  { label: "Dự kiến tới nơi", value: shortTime(route?.nodes.at(-1)?.detail ?? order.requestedArrival) },
                  { label: "Sức khỏe ngựa", value: health ? `${HORSE_CONDITION_META[health.condition].label}, ${shortTime(health.recordedAt)}` : "Chưa có ghi nhận" },
                ]}
              />
            )}
            {!running && (
              <FactList
                items={[
                  { label: "Nơi đón", value: order.origin.cityName },
                  { label: "Nơi giao", value: order.destination.cityName },
                  { label: "Khởi hành", value: formatDate(order.requestedDeparture) },
                  { label: "Mã đơn", value: order.orderCode },
                ]}
              />
            )}
          </div>
        )}
      </div>
    </section>
  );
}
