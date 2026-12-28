"use client";

import { useState } from "react";
import Link from "next/link";
import { AuthGuard } from "@/components/auth/auth-guard";
import { BarChart } from "@/components/ui/bar-chart";
import { LoadState } from "@/components/ui/load-state";
import { PillTabs } from "@/components/ui/pill-tabs";
import { StaffHeader } from "@/components/ui/staff-header";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { formatDate, toIsoDay } from "@/lib/format";
import { cn, downloadCsv } from "@/lib/utils";
import { managerService } from "@/services";
import type { RevenueGroupBy } from "@/types/manager";

type Tab = "revenue" | "onTime";

const COST_COLS = "grid-cols-[repeat(5,minmax(0,1fr))]";
const TYPE_COLS = "grid-cols-[minmax(0,2fr)_repeat(4,minmax(0,1fr))]";
const GROUP_COLS = "grid-cols-[minmax(0,2fr)_repeat(3,minmax(0,1fr))]";
const TYPE_LABELS = { DOMESTIC: "Nội địa", INTERNATIONAL: "Quốc tế" };
const num = (value: number) => value.toLocaleString("vi-VN", { maximumFractionDigits: 1 });
const percent = (value: number | null) => (value === null ? "—" : `${num(value)}%`);
/** Backend chỉ nhận khoảng tối đa 366 ngày, tính cả hai đầu. */
const shiftDay = (day: string, days: number) => new Date(Date.parse(day) + days * 86_400_000).toISOString().slice(0, 10);
const MAX_SPAN = 365;
const shortMoney = (value: number) => (value >= 1_000_000 ? `${num(value / 1_000_000)} tr` : `${num(value / 1000)}k`);

/** Kỳ chọn nhanh, tính đến hôm nay. */
function presetRange(key: string) {
  const today = new Date();
  const [year, month] = [today.getFullYear(), today.getMonth()];
  const starts: Record<string, Date> = {
    month: new Date(year, month, 1),
    quarter: new Date(year, month - (month % 3), 1),
    half: new Date(year, month - 5, 1),
    year: new Date(year, 0, 1),
  };
  return { from: toIsoDay(starts[key]), to: toIsoDay(today) };
}

const GROUPS: { value: RevenueGroupBy; label: string }[] = [
  { value: "MONTH", label: "tháng" },
  { value: "CUSTOMER", label: "khách hàng" },
  { value: "TRANSPORT_TYPE", label: "loại hình" },
];

const PRESETS = [
  { value: "month", label: "Tháng này" },
  { value: "quarter", label: "Quý này" },
  { value: "half", label: "6 tháng" },
  { value: "year", label: "Năm nay" },
];

/** Các tháng nằm trong khoảng ngày, để vẽ tỷ lệ đúng hạn theo tháng. */
function months(from: string, to: string) {
  const list: { label: string; from: string; to: string }[] = [];
  const end = new Date(`${to}T00:00:00Z`);
  for (let d = new Date(`${from.slice(0, 7)}-01T00:00:00Z`); d <= end && list.length < 13; d.setUTCMonth(d.getUTCMonth() + 1)) {
    const last = new Date(Date.UTC(d.getUTCFullYear(), d.getUTCMonth() + 1, 0));
    list.push({ label: `T${d.getUTCMonth() + 1}`, from: d.toISOString().slice(0, 10), to: last.toISOString().slice(0, 10) });
  }
  return list;
}

export default function ReportsPage() {
  const [tab, setTab] = useState<Tab>("revenue");
  const [range, setRange] = useState(() => presetRange("half"));
  const [groupBy, setGroupBy] = useState<RevenueGroupBy>("MONTH");
  const [picked, setPicked] = useState("");
  const { from, to } = range;
  const { data, error, loading, reload } = useAsync(async () => {
    const [revenue, costs, onTime, monthly] = await Promise.all([
      managerService.revenue(from, to, groupBy),
      managerService.costs(from, to),
      managerService.onTime(from, to),
      // shortcut: mỗi tháng một yêu cầu vì API đúng hạn không chia theo tháng, cần groupBy ở backend khi chậm.
      Promise.all(months(from, to).map(async (m) => ({ label: m.label, report: await managerService.onTime(m.from, m.to) }))),
    ]);
    return { revenue, costs, onTime, monthly };
  }, `${from}|${to}|${groupBy}`);

  // Mỗi loại tiền tính riêng, không bao giờ cộng chung.
  const currencies = [...new Set([...(data?.revenue.totals ?? []), ...(data?.costs.summaries ?? [])].map((item) => item.currency))];
  const currency = currencies.includes(picked) ? picked : (currencies[0] ?? "USD");
  const total = data?.revenue.totals.find((item) => item.currency === currency);
  const cost = data?.costs.summaries.find((item) => item.currency === currency);
  const groups = (data?.revenue.groups ?? []).filter((g) => g.currency === currency);
  const overruns = (data?.costs.topOverruns ?? []).filter((o) => o.currency === currency);
  // Lợi nhuận chỉ tính trên các đơn đã chốt chi phí: báo giá trừ chi phí thực tế của đúng những đơn đó.
  const profit = cost ? cost.totalQuotedPrice - cost.totalActualCost : 0;
  const margin = cost && cost.totalQuotedPrice > 0 ? (profit / cost.totalQuotedPrice) * 100 : null;
  const groupLabel = (g: { key: string; label: string }) => TYPE_LABELS[g.key as keyof typeof TYPE_LABELS] ?? g.label;
  const money = (value: number) => `${num(value)} ${currency}`;

  function exportCurrent() {
    if (!data) return;
    if (tab === "revenue") {
      downloadCsv("bao-cao-tai-chinh.csv", [
        [{ MONTH: "Kỳ", CUSTOMER: "Khách hàng", TRANSPORT_TYPE: "Loại hình" }[groupBy], "Tiền tệ", "Số đơn", "Doanh thu"],
        ...data.revenue.groups.map((g) => [groupLabel(g), g.currency, g.orderCount, g.totalRevenue]),
        [],
        ["Đơn vượt báo giá", "Tiền tệ", "Báo giá", "Thực tế", "Phát sinh duyệt", "Vượt"],
        ...data.costs.topOverruns.map((o) => [o.orderCode, o.currency, o.quotedPrice, o.actualCost, o.approvedExtraCost, o.variance]),
      ]);
    } else {
      downloadCsv("dung-han.csv", [
        ["Loại hình", "Số chuyến", "Đúng hạn", "Trễ", "Tỷ lệ (%)"],
        ...data.onTime.byTransportType.map((t) => [TYPE_LABELS[t.transportType], t.scheduledTrips, t.onTimeTrips, t.lateTrips, t.onTimeRatePercent ?? ""]),
      ]);
    }
  }

  const metrics: [string, string, string][] = !data
    ? []
    : tab === "revenue"
      ? [
          ["Doanh thu hoàn tất", money(total?.totalRevenue ?? 0), `${total?.orderCount ?? 0} đơn`],
          ["Chi phí thực tế", money(cost?.totalActualCost ?? 0), `${cost?.ordersWithActualCost ?? 0} trên ${cost?.orderCount ?? 0} đơn đã chốt`],
          ["Lợi nhuận gộp", money(profit), margin === null ? "Chưa có chi phí" : `Biên ${percent(margin)}`],
          ["Phát sinh đã duyệt", money(cost?.totalApprovedExtraCost ?? 0), "Do đổi lộ trình"],
        ]
      : [
          ["Tỷ lệ đúng hạn", percent(data.onTime.onTimeRatePercent), `${data.onTime.onTimeTrips} trên ${data.onTime.scheduledTrips} chuyến có lịch`],
          ["Chuyến đã giao", String(data.onTime.deliveredTrips), "Trong kỳ"],
          ["Chuyến trễ", String(data.onTime.lateTrips), `Trễ quá ${data.onTime.toleranceMinutes} phút`],
          ["Trễ trung bình", data.onTime.averageDelayMinutes === null ? "—" : `${data.onTime.averageDelayMinutes} phút`, data.onTime.maxDelayMinutes === null ? "Trên các chuyến trễ" : `Nhiều nhất ${data.onTime.maxDelayMinutes} phút`],
        ];

  return (
    <AuthGuard allowedRoles={["LOGISTICS_MANAGER"]}>
      <div className={cn(ui.PAGE, "space-y-[15px]")}>
        <StaffHeader title="Báo cáo tài chính" description={`Từ ${formatDate(from)} đến ${formatDate(to)}`}>
          <button type="button" className={ui.HEADER_BUTTON} disabled={!data || loading} onClick={exportCurrent}>
            Xuất CSV
          </button>
        </StaffHeader>

        <div className={ui.FILTER_BAR}>
          <PillTabs
            value={tab}
            onChange={setTab}
            options={[
              { value: "revenue", label: "Doanh thu & chi phí" },
              { value: "onTime", label: "Đúng hạn" },
            ]}
          />
          <PillTabs
            value={PRESETS.find((p) => presetRange(p.value).from === from && presetRange(p.value).to === to)?.value ?? ""}
            onChange={(value) => setRange(presetRange(value))}
            options={PRESETS}
          />
          <div className="flex flex-wrap items-center gap-2">
            <input type="date" aria-label="Từ ngày" value={from} max={to} onChange={(e) => e.target.value && setRange({ from: e.target.value, to: [to, shiftDay(e.target.value, MAX_SPAN)].sort()[0] })} className={ui.CONTROL} />
            <span aria-hidden="true">–</span>
            <input type="date" aria-label="Đến ngày" value={to} min={from} onChange={(e) => e.target.value && setRange({ from: [from, shiftDay(e.target.value, -MAX_SPAN)].sort()[1], to: e.target.value })} className={ui.CONTROL} />
            {tab === "revenue" && (
              <select aria-label="Xem doanh thu theo" value={groupBy} onChange={(e) => setGroupBy(e.target.value as RevenueGroupBy)} className={ui.CONTROL}>
                {GROUPS.map((g) => (
                  <option key={g.value} value={g.value}>
                    Theo {g.label}
                  </option>
                ))}
              </select>
            )}
            {tab === "revenue" && currencies.length > 1 && (
              <select aria-label="Loại tiền" value={currency} onChange={(e) => setPicked(e.target.value)} className={ui.CONTROL}>
                {currencies.map((code) => (
                  <option key={code} value={code}>
                    {code}
                  </option>
                ))}
              </select>
            )}
          </div>
        </div>

        {(!data || loading) && <LoadState error={error} onRetry={reload} />}

        {data && !loading && (
          <>
            <dl className="grid gap-[15px] sm:grid-cols-2 lg:grid-cols-4">
              {metrics.map(([label, value, hint]) => (
                <div key={label} className="rounded-[15px] border bg-card px-5 py-[15px] text-xs">
                  <dt className="text-muted-foreground">{label}</dt>
                  <dd className="text-xl font-semibold tabular-nums">{value}</dd>
                  <dd className="text-muted-foreground">{hint}</dd>
                </div>
              ))}
            </dl>
            {tab === "revenue" ? (
              <>
                {groupBy === "MONTH" ? (
                  <BarChart
                    title={`Doanh thu theo tháng (${currency})`}
                    bars={groups.map((g) => ({ label: `T${Number(g.key.slice(-2))}`, value: g.totalRevenue, text: shortMoney(g.totalRevenue) }))}
                  />
                ) : (
                  <section className={ui.TABLE_CARD}>
                    <div className="min-w-[640px]">
                      <h2 className="px-[13px] text-[15px] font-semibold">
                        Doanh thu theo {GROUPS.find((g) => g.value === groupBy)?.label} ({currency})
                      </h2>
                      <div className={cn(ui.HEAD_ROW, GROUP_COLS)}>
                        <span>{groupBy === "CUSTOMER" ? "Khách hàng" : "Loại hình"}</span>
                        <span>Số đơn</span>
                        <span>Doanh thu</span>
                        <span>Tỷ trọng</span>
                      </div>
                      {[...groups]
                        .sort((a, b) => b.totalRevenue - a.totalRevenue)
                        .map((g) => (
                          <div key={g.key} className={cn(ui.BODY_ROW, GROUP_COLS, "tabular-nums")}>
                            <span className="font-semibold">{groupLabel(g)}</span>
                            <span>{g.orderCount}</span>
                            <span>{num(g.totalRevenue)}</span>
                            <span>{percent(total?.totalRevenue ? (g.totalRevenue / total.totalRevenue) * 100 : null)}</span>
                          </div>
                        ))}
                      {groups.length === 0 && <p className="px-[13px] py-4 text-sm text-muted-foreground">Chưa có doanh thu trong kỳ.</p>}
                    </div>
                  </section>
                )}
                <section className={ui.TABLE_CARD}>
                  <div className="min-w-[640px]">
                    <h2 className="px-[13px] text-[15px] font-semibold">Đơn vượt báo giá ({overruns.length})</h2>
                    <div className={cn(ui.HEAD_ROW, COST_COLS)}>
                      <span>Đơn</span>
                      <span>Báo giá</span>
                      <span>Chi phí thực tế</span>
                      <span>Phát sinh duyệt</span>
                      <span>Vượt</span>
                    </div>
                    {overruns.map((o) => (
                      <Link key={o.orderId} href={`/orders/${o.orderId}`} className={cn(ui.BODY_ROW, COST_COLS, "tabular-nums hover:bg-uma-white/50")}>
                        <span className="font-semibold">{o.orderCode}</span>
                        <span>{num(o.quotedPrice)}</span>
                        <span>{num(o.actualCost)}</span>
                        <span>{num(o.approvedExtraCost)}</span>
                        <span className="font-semibold text-destructive">+{num(o.variance)}</span>
                      </Link>
                    ))}
                    {overruns.length === 0 && <p className="px-[13px] py-4 text-sm text-muted-foreground">Không có đơn nào vượt báo giá trong kỳ.</p>}
                  </div>
                </section>
              </>
            ) : (
              <>
                <BarChart
                  title="Tỷ lệ đúng hạn theo tháng"
                  bars={data.monthly.map((m) => ({ label: m.label, value: m.report.onTimeRatePercent ?? 0, text: percent(m.report.onTimeRatePercent) }))}
                />
                <section className={ui.TABLE_CARD}>
                  <div className="min-w-[640px]">
                    <h2 className="px-[13px] text-[15px] font-semibold">Theo loại hình</h2>
                    <div className={cn(ui.HEAD_ROW, TYPE_COLS)}>
                      <span>Loại hình</span>
                      <span>Số chuyến</span>
                      <span>Đúng hạn</span>
                      <span>Trễ</span>
                      <span>Tỷ lệ</span>
                    </div>
                    {data.onTime.byTransportType.map((t) => (
                      <div key={t.transportType} className={cn(ui.BODY_ROW, TYPE_COLS, "tabular-nums")}>
                        <span className="font-semibold">{TYPE_LABELS[t.transportType]}</span>
                        <span>{t.scheduledTrips}</span>
                        <span>{t.onTimeTrips}</span>
                        <span>{t.lateTrips}</span>
                        <span className="font-semibold">{percent(t.onTimeRatePercent)}</span>
                      </div>
                    ))}
                  </div>
                </section>
              </>
            )}
          </>
        )}
      </div>
    </AuthGuard>
  );
}
