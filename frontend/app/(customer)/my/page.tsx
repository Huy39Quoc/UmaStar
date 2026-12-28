"use client";

import Link from "next/link";
import { Folio } from "@/components/customer/folio";
import { HomeHero } from "@/components/customer/home-hero";
import { HorsePortrait } from "@/components/customer/horse-portrait";
import { OrderRow } from "@/components/customer/order-row";
import { TaskList } from "@/components/customer/task-list";
import { LoadState } from "@/components/ui/load-state";
import { useAsync } from "@/hooks";
import { LINK, SHEET } from "@/lib/customer-classes";
import { customerTasks, isActive } from "@/lib/customer-rules";
import { horsePhotos, horseWhereabouts } from "@/lib/customer-horses";
import { customerService } from "@/services";

export default function CustomerHomePage() {
  const { data, error, reload } = useAsync(customerService.overview, "customer-overview");
  if (!data) {
    return (
      <div className={`${SHEET} mt-[72px] pt-10`}>
        <LoadState error={error} onRetry={reload} />
      </div>
    );
  }

  const tasks = customerTasks(data.orders, data.documents);
  const upcoming = data.orders
    .filter((order) => isActive(order.status) && order.status !== "IN_TRANSIT" && order.status !== "DELIVERED")
    .sort((a, b) => a.requestedDeparture.localeCompare(b.requestedDeparture));
  const photos = horsePhotos(data.orders);

  return (
    <>
      <HomeHero {...data} />
      <div className={`${SHEET} py-4`}>
        {tasks.length > 0 && (
          <Folio title="Đang chờ bạn">
            <TaskList tasks={tasks} />
          </Folio>
        )}
        {upcoming.length > 0 && (
          <Folio
            title="Sắp khởi hành"
            aside={
              <Link href="/my/orders" className={`${LINK} text-foreground`}>
                Xem tất cả chuyến đi
              </Link>
            }
          >
            <ul className="-my-6 divide-y divide-border">
              {upcoming.map((order) => (
                <OrderRow key={order.id} order={order} documents={data.documents[order.id]} />
              ))}
            </ul>
          </Folio>
        )}
        {data.horses.length > 0 && (
          <Folio
            title="Chuồng ngựa"
            aside={
              <Link href="/my/horses" className={`${LINK} text-foreground`}>
                Xem {data.horses.length} hồ sơ ngựa
              </Link>
            }
          >
            <ul className="-mx-5 flex snap-x gap-5 overflow-x-auto px-5 pb-2 [scrollbar-width:none] sm:mx-0 sm:px-0">
              {data.horses.map((horse) => (
                <li key={horse.id} className="w-[168px] shrink-0 snap-start">
                  <HorsePortrait name={horse.name} photo={photos.get(horse.id)} />
                  <p className="mt-3 text-base font-semibold leading-snug">{horse.name}</p>
                  <p className="text-sm text-muted-foreground">{horseWhereabouts(horse.id, data.orders)}</p>
                </li>
              ))}
            </ul>
          </Folio>
        )}
      </div>
    </>
  );
}
