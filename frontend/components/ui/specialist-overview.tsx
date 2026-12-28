"use client";

import Link from "next/link";
import { BarChart } from "@/components/ui/bar-chart";
import { LoadState } from "@/components/ui/load-state";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import { useCountryFlag } from "@/hooks/use-country-flag";
import type { SpecialistOverviewProps } from "@/interfaces/document";
import { formatDate, ORDER_STATUS_META } from "@/lib/format";
import { isInEffect } from "@/lib/regulation-rules";
import { managerService } from "@/services";
import type { ApprovalStatus } from "@/types/domain";

const CARD = "rounded-2xl border bg-card";
const BARS: [ApprovalStatus, string][] = [
  ["MISSING", "Thiếu"],
  ["SUBMITTED", "Đã nộp"],
  ["UNDER_REVIEW", "Thẩm định"],
  ["APPROVED", "Đạt"],
  ["REJECTED", "Từ chối"],
];

export function SpecialistOverview({ userId }: SpecialistOverviewProps) {
  const { data, error, reload } = useAsync(async () => {
    const [rows, regulations] = await Promise.all([managerService.orderDocuments(), managerService.allRegulations()]);
    return { rows: rows.filter((row) => row.order.specialist?.id === userId), regulations: regulations.filter(isInEffect), now: Date.now() };
  }, userId);

  const flag = useCountryFlag();

  if (!data) return <LoadState error={error} onRetry={reload} />;

  const { rows, regulations, now } = data;
  const documents = rows.flatMap((row) => row.docs.horses.flatMap((horse) => horse.documents));
  const count = (status: ApprovalStatus) => documents.filter((doc) => doc.approvalStatus === status).length;
  // Chỉ đơn đang xử lý giấy tờ mới còn việc để nộp và chờ duyệt.
  const processing = rows.filter((row) => row.order.status === "DOC_PROCESSING");
  const open = processing.flatMap((row) => row.docs.horses.flatMap((horse) => horse.documents));
  const reviewing = open.filter((doc) => doc.approvalStatus === "UNDER_REVIEW");
  const international = rows.filter((row) => row.order.transportType === "INTERNATIONAL").length;
  const stats = [
    ["Đơn được giao", rows.length, `${international} quốc tế · ${rows.length - international} nội địa`],
    ["Chờ nộp cơ quan", open.filter((doc) => doc.approvalStatus === "SUBMITTED").length, "Đã có tệp đính kèm"],
    ["Chờ cơ quan duyệt", reviewing.length, `Tại ${new Set(reviewing.map((doc) => doc.agency)).size} cơ quan`],
    ["Quy định hiệu lực", regulations.length, `Trên ${new Set(regulations.map((item) => item.countryId)).size} quốc gia`],
  ] as const;
  const approved = count("APPROVED");
  const recent = [...rows].sort((a, b) => b.order.createdAt.localeCompare(a.order.createdAt)).slice(0, 4);
  // Đơn còn giấy chưa đạt và đi sớm nhất.
  const urgent = processing
    .filter((row) => row.docs.approvedCount < row.docs.totalCount)
    .sort((a, b) => a.order.requestedDeparture.localeCompare(b.order.requestedDeparture))[0];
  const late = urgent && Date.parse(urgent.order.requestedDeparture) < now;

  return (
    <div className="space-y-5">
      <header className="min-h-[58px] lg:pr-[340px]">
        <h1 className="text-2xl font-semibold">Tổng quan Thủ tục & Kiểm dịch</h1>
        <p className="text-[13px] text-muted-foreground">Đơn được phân công, tiến độ giấy tờ và quy định quốc gia.</p>
      </header>

      <div className="grid gap-[21px] xl:grid-cols-[minmax(0,675fr)_minmax(0,367fr)]">
        <div className="space-y-5">
          <section className={`${CARD} grid gap-3 p-3.5 sm:grid-cols-4 sm:gap-0 sm:divide-x sm:divide-border-subtle`}>
            {stats.map(([label, value, hint]) => (
              <div key={label} className="sm:px-3.5 sm:first:pl-0">
                <p className="text-sm text-muted-foreground">{label}</p>
                <p className="font-mono text-2xl font-semibold tabular-nums">{String(value).padStart(2, "0")}</p>
                <p className="text-xs text-muted-foreground">{hint}</p>
              </div>
            ))}
          </section>


          <section className={`${CARD} overflow-x-auto px-[21px] py-3`}>
            <h2 className="text-lg font-semibold">Đơn được phân công gần đây</h2>
            <table className="mt-1 w-full min-w-[520px] text-left text-sm">
              <thead className="text-[13px] text-muted-foreground">
                <tr className="border-b border-border-subtle">
                  <th className="pb-1 font-medium">Mã đơn</th>
                  <th className="pb-1 font-medium">Khách hàng & Tuyến</th>
                  <th className="pb-1 font-medium">Giấy đã đạt</th>
                  <th className="pb-1 font-medium">Trạng thái</th>
                </tr>
              </thead>
              <tbody>
                {recent.map(({ order, docs }) => (
                  <tr key={order.id} className="h-[38px] border-b border-border-subtle last:border-0">
                    <td className="font-mono font-medium">
                      <Link href={`/documents/${order.id}`}>{order.orderCode}</Link>
                    </td>
                    <td>
                      {order.customerName} · {flag(order.origin.countryId)}
                      {order.origin.cityName} → {flag(order.destination.countryId)}
                      {order.destination.cityName}
                    </td>
                    <td className="font-mono">
                      {docs.approvedCount}/{docs.totalCount}
                    </td>
                    <td>
                      <StatusBadge dot {...ORDER_STATUS_META[order.status]} className="whitespace-nowrap" />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {recent.length === 0 && <p className="py-3 text-sm">Chưa có đơn nào được phân công.</p>}
          </section>
        </div>

        <div className="space-y-5">
          <section className="rounded-[17px] bg-[image:var(--decision-surface)] p-[22px] text-uma-white shadow-lg">
            <p className="text-sm font-semibold text-uma-champagne">Ưu tiên thẩm định</p>
            {urgent ? (
              <>
                <h2 className="mt-4 text-2xl font-semibold">{late ? "Hồ sơ đã quá ngày xuất phát" : "Hồ sơ sắp tới ngày xuất phát"}</h2>
                <p className="mt-2 font-mono text-[13px] opacity-80">
                  {urgent.order.orderCode} · {flag(urgent.order.origin.countryId)}
                {urgent.order.origin.cityName} → {flag(urgent.order.destination.countryId)}
                {urgent.order.destination.cityName}
                </p>
                <p className="mt-5 text-[15px]">
                  Khởi hành {formatDate(urgent.order.requestedDeparture)} · {urgent.docs.approvedCount}/{urgent.docs.totalCount} giấy đạt
                </p>
                <Link
                  href={`/documents/${urgent.order.id}`}
                  className="mt-6 inline-flex min-h-[40px] items-center rounded-[10px] bg-accent px-6 text-sm font-semibold text-accent-foreground"
                >
                  Mở thẩm định hồ sơ
                </Link>
              </>
            ) : (
              <p className="mt-3 text-[15px]">Không còn hồ sơ nào chờ thẩm định.</p>
            )}
          </section>
          <BarChart
            title={`Tiến độ giấy tờ toàn bộ đơn · ${approved}/${documents.length} đạt`}
            bars={BARS.map(([status, label]) => ({ label, value: count(status), text: String(count(status)) }))}
          />
        </div>
      </div>
    </div>
  );
}
