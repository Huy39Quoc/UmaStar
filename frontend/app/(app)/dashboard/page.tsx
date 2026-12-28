"use client";

import Link from "next/link";
import { Inbox } from "lucide-react";
import { CoordinatorOverview } from "@/components/ui/coordinator-overview";
import { EmptyState } from "@/components/ui/empty-state";
import { LoadState } from "@/components/ui/load-state";
import { SpecialistOverview } from "@/components/ui/specialist-overview";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import { formatDateTime, INCIDENT_TYPE_LABELS, ORDER_STATUS_META, ROLE_LABELS, toIsoDay } from "@/lib/format";
import { managerService, orderService } from "@/services";
import { useAuthStore } from "@/stores";

const CARD = "rounded-2xl border bg-card";
const number = new Intl.NumberFormat("vi-VN", { maximumFractionDigits: 1 });

export default function DashboardPage() {
  const user = useAuthStore((s) => s.user);
  const isManager = user?.role === "LOGISTICS_MANAGER";
  const overview = useAsync(async () => {
    if (!isManager) return null;
    const to = new Date();
    const from = new Date(to.getFullYear(), to.getMonth() - 5, 1);
    const [fromDay, toDay] = [from, to].map(toIsoDay);
    const [revenue, costs, onTime, orders, waiting, changes, incidents] = await Promise.all([
      managerService.revenue(fromDay, toDay),
      managerService.costs(fromDay, toDay),
      managerService.onTime(fromDay, toDay),
      orderService.search({ page: 0, size: 5 }),
      // Đơn gửi sớm nhất cần duyệt trước.
      orderService.search({ status: "PENDING", sort: "createdAt,asc", page: 0, size: 3 }),
      managerService.routeChanges(),
      managerService.incidents(),
    ]);
    const change = changes.find((item) => item.status === "PENDING");
    return {
      revenue,
      costs,
      onTime,
      orders: orders.content,
      waiting,
      change,
      incident: incidents.find((item) => item.id === change?.incidentId),
      related: change ? await orderService.get(change.orderId) : null,
    };
  }, String(isManager));

  if (!user) return null;

  if (user.role === "TRANSPORT_SPECIALIST") return <SpecialistOverview userId={user.id} />;

  if (user.role === "FLEET_COORDINATOR") return <CoordinatorOverview />;

  if (!isManager) {
    const mobile = user.role === "DRIVER" || user.role === "ESCORT";
    return (
      <EmptyState
        icon={Inbox}
        title={`Chào ${user.fullName}`}
        description={
          mobile
            ? "Chuyến đi của bạn được quản lý trên ứng dụng di động UmaStar."
            : `Trang tổng quan cho ${ROLE_LABELS[user.role]} đang được hoàn thiện.`
        }
      />
    );
  }

  if (!overview.data) return <LoadState error={overview.error} onRetry={overview.reload} />;

  const { revenue, costs, onTime, orders, waiting, change, incident, related } = overview.data;
  // shortcut: chỉ lấy loại tiền đầu tiên, cần tách theo tiền tệ khi có đơn không dùng USD.
  const money = costs.summaries[0];
  const currency = money?.currency ?? "USD";
  const completed = revenue.totals.find((item) => item.currency === currency);
  const months = revenue.groups.filter((g) => g.currency === currency).slice(-6);
  const latest = months[months.length - 1];
  const max = Math.max(1, ...months.map((g) => g.totalRevenue));
  const margin =
    money && money.totalQuotedPrice > 0
      ? `${number.format(((money.totalQuotedPrice - money.totalActualCost) / money.totalQuotedPrice) * 100)}%`
      : "—";
  const stats = [
    ["Doanh thu đã hoàn tất", completed ? `${number.format(completed.totalRevenue)} ${currency}` : "—"],
    ["Biên lợi nhuận gộp", margin],
    ["Tỷ lệ đúng hạn", onTime.onTimeRatePercent === null ? "—" : `${number.format(onTime.onTimeRatePercent)}%`],
  ];

  return (
    <div className="space-y-5">
      <header className="min-h-[58px] lg:pr-[340px]">
        <h1 className="text-2xl font-semibold">Tổng quan điều hành</h1>
        <p className="text-[13px] text-muted-foreground">
          Đơn vận chuyển, tiến độ chuyến và các quyết định đang chờ.
        </p>
      </header>

      <div className="grid gap-[21px] xl:grid-cols-[minmax(0,675fr)_minmax(0,367fr)]">
        <div className="space-y-5">
          <section className={`${CARD} grid gap-3 p-3.5 sm:min-h-[89px] sm:grid-cols-3 sm:gap-0 sm:divide-x sm:divide-border-subtle`}>
            {stats.map(([label, value]) => (
              <div key={label} className="sm:px-3.5 sm:first:pl-0">
                <p className="text-sm text-muted-foreground">{label}</p>
                <p className="text-2xl font-semibold tabular-nums">{value}</p>
              </div>
            ))}
          </section>

          <section className={`${CARD} flex min-h-[256px] flex-wrap gap-4 p-5`}>
            <div className="flex w-[220px] flex-col">
              <h2 className="whitespace-nowrap text-[21px] font-semibold">Doanh thu theo tháng</h2>
              <p className="mt-2 text-[30px] font-semibold tabular-nums">
                {latest ? `${number.format(latest.totalRevenue)} ${currency}` : "—"}
              </p>
              <p className="text-sm">{latest && `Tháng ${latest.key.slice(5)}/${latest.key.slice(0, 4)}`}</p>
              <p className="mt-auto text-[13px] text-muted-foreground">
                {months.length > 0 && `T${Number(months[0].key.slice(5, 7))} – T${Number(latest.key.slice(5, 7))}`}
              </p>
            </div>
            <ul className="flex flex-1 items-end gap-[43px] pb-3">
              {months.map((g) => (
                <li key={g.key} className="flex flex-col items-center gap-3 text-xs">
                  <span
                    className="flex h-[139px] w-[18px] items-end rounded-lg bg-[var(--chart-track)]"
                    title={`${number.format(g.totalRevenue)} ${currency}`}
                  >
                    <span
                      className="w-full rounded-lg bg-[image:var(--chart-bar)]"
                      style={{ height: `${(g.totalRevenue / max) * 84}%` }}
                    />
                  </span>
                  T{Number(g.key.slice(5, 7))}
                </li>
              ))}
            </ul>
          </section>

          <section className={`${CARD} min-h-[301px] overflow-x-auto px-[21px] py-3`}>
            <h2 className="text-[22px] font-semibold">Đơn vận chuyển</h2>
            <table className="mt-1 w-full min-w-[520px] table-fixed text-left text-[15px]">
              <thead className="text-[13px] text-muted-foreground">
                <tr className="border-b border-border-subtle">
                  <th className="w-[188px] pb-1 font-medium">Mã đơn</th>
                  <th className="w-[222px] pb-1 font-medium">Tuyến vận chuyển</th>
                  <th className="pb-1 font-medium">Trạng thái</th>
                </tr>
              </thead>
              <tbody>
                {orders.map((order) => (
                  <tr key={order.id} className="h-[38px] border-b border-border-subtle last:border-0">
                    <td className="font-medium">
                      <Link href={`/orders/${order.id}`}>{order.orderCode}</Link>
                    </td>
                    <td>
                      {order.origin.cityName} → {order.destination.cityName}
                    </td>
                    <td>
                      <StatusBadge
                        label={ORDER_STATUS_META[order.status].label}
                        tone={ORDER_STATUS_META[order.status].tone}
                      />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {orders.length === 0 && <p className="py-3 text-sm">Chưa có đơn vận chuyển.</p>}
          </section>
        </div>

        <div className="space-y-6">
          <section className="min-h-[308px] rounded-[17px] bg-[image:var(--decision-surface)] p-[22px] text-uma-white shadow-lg">
            <p className="text-sm font-semibold text-uma-champagne">Chờ Manager duyệt</p>
            {change ? (
              <>
                <h2 className="mt-4 text-2xl font-semibold">Đề xuất đổi lộ trình</h2>
                <p className="mt-2 text-[13px] opacity-80">
                  {change.orderCode}
                  {incident && `   ·   ${INCIDENT_TYPE_LABELS[incident.incidentType]}`}
                </p>
                <p className="mt-5 min-h-[38px] max-w-[290px] text-[15px] leading-[19px]">
                  {incident?.description ?? change.newRouteSummary}
                </p>
                <Link
                  href={change.incidentId ? `/incidents/${change.incidentId}` : "/incidents"}
                  className="mt-[27px] inline-flex min-h-[40px] items-center rounded-[10px] bg-accent px-9 text-sm font-semibold text-accent-foreground"
                >
                  Xem phương án
                </Link>
              </>
            ) : (
              <p className="mt-3 text-[15px]">Không có đề xuất đổi lộ trình nào đang chờ.</p>
            )}
          </section>

          <section className={`${CARD} p-5`}>
            <h2 className="text-sm font-semibold">Đơn chờ duyệt ({waiting.totalElements})</h2>
            {waiting.content.length === 0 && <p className="mt-2 text-sm text-muted-foreground">Không có đơn nào đang chờ.</p>}
            <ul className="mt-1">
              {waiting.content.map((order) => (
                <li key={order.id} className="border-b border-border-subtle last:border-0">
                  <Link href={`/orders/${order.id}`} className="block py-2.5">
                    <span className="block text-[15px] font-medium">{order.orderCode}</span>
                    <span className="block text-[13px] text-muted-foreground">
                      {order.customerName} · gửi {formatDateTime(order.createdAt)}
                    </span>
                  </Link>
                </li>
              ))}
            </ul>
          </section>

          {related && (
            <Link href={`/orders/${related.id}`} className={`${CARD} block min-h-[147px] p-5`}>
              <p className="text-sm text-muted-foreground">Chuyến liên quan</p>
              <p className="mt-2 text-[22px] font-semibold">
                {related.origin.cityName} → {related.destination.cityName}
              </p>
              <p className="mt-4 text-sm text-muted-foreground">
                {related.customerName}   ·   {related.horseCount} ngựa
              </p>
            </Link>
          )}
        </div>
      </div>
    </div>
  );
}
