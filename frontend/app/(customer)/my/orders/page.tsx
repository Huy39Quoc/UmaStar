"use client";

import { useState } from "react";
import Link from "next/link";
import { OrderRow } from "@/components/customer/order-row";
import { WorkHeader } from "@/components/customer/work-header";
import { Input } from "@/components/ui/input";
import { LoadState } from "@/components/ui/load-state";
import { Tabs } from "@/components/ui/tabs";
import { useAsync } from "@/hooks";
import { BUTTON_PRIMARY, FIELD, SHEET } from "@/lib/customer-classes";
import { isActive } from "@/lib/customer-rules";
import { customerService } from "@/services";

export default function CustomerOrdersPage() {
  const { data, error, reload } = useAsync(customerService.overview, "customer-orders");
  const [tab, setTab] = useState<"active" | "closed">("active");
  const [keyword, setKeyword] = useState("");

  const active = data?.orders.filter((order) => isActive(order.status)) ?? [];
  const closed = data?.orders.filter((order) => !isActive(order.status)) ?? [];
  const shown = (tab === "active" ? active : closed)
    .filter((order) =>
      [order.orderCode, order.origin.cityName, order.destination.cityName, ...order.horses.flatMap((horse) => [horse.horseName, horse.microchipNo])]
        .join(" ")
        .toLowerCase()
        .includes(keyword.trim().toLowerCase()),
    )
    // Chuyến sắp tới đọc từ gần tới xa, chuyến đã xong đọc từ mới tới cũ.
    .sort((a, b) => a.requestedDeparture.localeCompare(b.requestedDeparture) * (tab === "active" ? 1 : -1));

  return (
    <div className={`${SHEET} pb-12`}>
      <WorkHeader title="Chuyến đi">
        <Link href="/my/orders/new" className={BUTTON_PRIMARY}>
          Đặt chuyến mới
        </Link>
      </WorkHeader>
      {!data && <LoadState error={error} onRetry={reload} />}
      {data && (
        <>
          <div className="flex flex-wrap items-center justify-between gap-4 border-b border-border pb-5">
            <Tabs
              value={tab}
              onChange={setTab}
              options={[
                { value: "active", label: `Đang thực hiện (${active.length})` },
                { value: "closed", label: `Đã kết thúc (${closed.length})` },
              ]}
            />
            <div className="w-full sm:w-80">
              <Input type="search" aria-label="Tìm chuyến đi" placeholder="Tìm mã đơn, ngựa, thành phố" className={FIELD} value={keyword} onChange={(event) => setKeyword(event.target.value)} />
            </div>
          </div>
          <ul className="divide-y divide-border">
            {shown.map((order) => (
              <OrderRow key={order.id} order={order} documents={data.documents[order.id]} />
            ))}
          </ul>
          {!shown.length && (
            <p className="py-12 text-lg text-muted-foreground">
              {keyword ? "Không có chuyến nào khớp với từ bạn tìm." : tab === "active" ? "Bạn chưa có chuyến nào đang thực hiện." : "Chưa có chuyến nào kết thúc."}
            </p>
          )}
        </>
      )}
    </div>
  );
}
