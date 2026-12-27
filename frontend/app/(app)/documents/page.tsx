"use client";

import { useState } from "react";
import Link from "next/link";
import { AuthGuard } from "@/components/auth/auth-guard";
import { FilterBar } from "@/components/ui/filter-bar";
import { FilterSelect } from "@/components/ui/filter-select";
import { ListTable } from "@/components/ui/list-table";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import { useCountryFlag } from "@/hooks/use-country-flag";
import * as ui from "@/lib/figma-classes";
import { formatDate, ORDER_STATUS_META } from "@/lib/format";
import { cn } from "@/lib/utils";
import { managerService } from "@/services";
import { useAuthStore } from "@/stores";
import type { OrderStatus } from "@/types/domain";

// Thứ tự cũng là độ ưu tiên xử lý.
const PROGRESS = [
  { label: "Bị từ chối", tone: "danger" },
  { label: "Thiếu hồ sơ", tone: "warning" },
  { label: "Đang thẩm định", tone: "inspection" },
  { label: "Đủ hồ sơ", tone: "success" },
  { label: "Chưa có danh mục", tone: "neutral" },
] as const;
const BEFORE_DEPARTURE: OrderStatus[] = ["PENDING", "APPROVED", "DOC_PROCESSING", "READY"];
const DAY = 86_400_000;
const ROUTES = [
  { value: "international", label: "Quốc tế" },
  { value: "domestic", label: "Nội địa" },
];
const DEPARTURES = [
  { value: "7", label: "Trong 7 ngày" },
  { value: "30", label: "Trong 30 ngày" },
  { value: "overdue", label: "Đã quá ngày" },
];

function progressRank(total: number, approved: number, missing: number, rejected: number) {
  if (total === 0) return 4;
  if (rejected > 0) return 0;
  if (missing > 0) return 1;
  return approved === total ? 3 : 2;
}

export default function DocumentsPage() {
  const [keyword, setKeyword] = useState("");
  const [progress, setProgress] = useState("");
  const [route, setRoute] = useState("");
  const [status, setStatus] = useState("");
  const [departureRange, setDepartureRange] = useState("");
  const user = useAuthStore((s) => s.user);
  const flag = useCountryFlag();
  const specialist = user?.role === "TRANSPORT_SPECIALIST";
  const { data, error, loading, reload } = useAsync(async () => {
    const rows = (await managerService.orderDocuments()).map(({ order, docs }) => {
      const rank = progressRank(docs.totalCount, docs.approvedCount, docs.missingCount, docs.rejectedCount);
      const departure = Date.parse(order.requestedDeparture);
      const days = BEFORE_DEPARTURE.includes(order.status) ? Math.ceil((departure - Date.now()) / DAY) : null;
      return { order, docs, rank, days, departure };
    });
    // Giấy có vấn đề lên đầu, cùng mức thì đơn đi sớm hơn đứng trước.
    return rows.sort((a, b) => a.rank - b.rank || a.departure - b.departure);
  }, "documents");

  // Chuyên viên chỉ thấy đơn mình được giao.
  const all = (data ?? []).filter((row) => !specialist || row.order.specialist?.id === user.id);
  const problems = all.filter((row) => row.rank < 2).length;
  const rows = all.filter(
    ({ order, rank, days }) =>
      (!progress || PROGRESS[rank].label === progress) &&
      (!status || order.status === status) &&
      (!route || (order.origin.countryId === order.destination.countryId) === (route === "domestic")) &&
      (!departureRange || (days !== null && (departureRange === "overdue" ? days < 0 : days >= 0 && days <= Number(departureRange)))) &&
      `${order.orderCode} ${order.customerName} ${order.origin.cityName} ${order.destination.cityName} ${order.specialist?.fullName ?? ""}`
        .toLowerCase()
        .includes(keyword.trim().toLowerCase()),
  );
  const statuses = [...new Set(all.map((row) => row.order.status))];

  return (
    <AuthGuard allowedRoles={["LOGISTICS_MANAGER", "TRANSPORT_SPECIALIST"]}>
      <div className={ui.LIST_PAGE}>
        <StaffHeader
          title={specialist ? "Danh sách Hồ sơ Kiểm dịch" : "Giám sát Hồ sơ Kiểm dịch"}
          description={specialist ? `${all.length} đơn được giao, ${problems} đơn thiếu hoặc bị từ chối giấy tờ` : `${problems} đơn có giấy tờ thiếu hoặc bị từ chối`}
        >
          {!specialist && (
            <Link href="/orders" className={ui.HEADER_BUTTON}>
              Xem đơn vận chuyển
            </Link>
          )}
        </StaffHeader>

        <FilterBar
          search={{ value: keyword, onChange: setKeyword, label: "Tìm hồ sơ", placeholder: specialist ? "Tìm mã đơn, CLB, tuyến đường..." : "Tìm mã đơn, CLB, tuyến đường, chuyên viên..." }}
        >
          {specialist ? (
            <>
              <FilterSelect className="sm:w-[190px]" label="Loại tuyến" value={route} onChange={setRoute} allLabel="Tất cả" options={ROUTES} />
              <FilterSelect
                className="sm:w-[190px]"
                label="Trạng thái"
                value={status}
                onChange={setStatus}
                allLabel={`Tất cả (${all.length})`}
                options={statuses.map((value) => ({ value, label: `${ORDER_STATUS_META[value].label} (${all.filter((row) => row.order.status === value).length})` }))}
              />
              <FilterSelect className="sm:w-[190px]" label="Ngày khởi hành" value={departureRange} onChange={setDepartureRange} allLabel="Tất cả" options={DEPARTURES} />
            </>
          ) : (
            <FilterSelect
              label="Tiến độ"
              value={progress}
              onChange={setProgress}
              allLabel={`Tất cả (${all.length})`}
              options={PROGRESS.map(({ label }, rank) => ({ value: label, label: `${label} (${all.filter((row) => row.rank === rank).length})` }))}
            />
          )}
        </FilterBar>

        <ListTable
          rows={rows}
          rowKey={({ order }) => order.id}
          rowHref={({ order }) => (specialist && order.status === "IN_TRANSIT" ? `/orders/${order.id}/journey` : `/documents/${order.id}`)}
          minWidth={960}
          noun="đơn"
          loading={loading}
          error={error}
          onRetry={reload}
          emptyText="Không có hồ sơ nào phù hợp."
          columns={[
            { header: "Mã đơn", sortValue: ({ order }) => order.orderCode, width: "112px", className: "font-mono font-medium", cell: ({ order }) => order.orderCode },
            {
              header: "Khách hàng & Tuyến",
              sortValue: ({ order }) => order.customerName,
              width: "minmax(220px,1fr)",
              className: "font-medium",
              cell: ({ order }) => (
                <span>
                  {order.customerName} · {flag(order.origin.countryId)}
                  {order.origin.cityName} → {flag(order.destination.countryId)}
                  {order.destination.cityName}
                </span>
              ),
            },
            specialist
              ? { header: "Số ngựa", sortValue: ({ order }) => order.horseCount, width: "90px", className: "font-mono", cell: ({ order }) => `${order.horseCount} ngựa` }
              : { header: "Chuyên viên", sortValue: ({ order }) => order.specialist?.fullName ?? "", width: "126px", cell: ({ order }) => order.specialist?.fullName ?? "Chưa phân công" },
            {
              header: "Giấy đã đạt",
              sortValue: ({ docs }) => (docs.totalCount ? docs.approvedCount / docs.totalCount : -1),
              width: "190px",
              cell: ({ docs }) => (
                <span className="block space-y-1">
                  <span className="block font-medium">
                    {docs.approvedCount}/{docs.totalCount}
                    {docs.rejectedCount > 0 && <span className="text-destructive"> · {docs.rejectedCount} từ chối</span>}
                    {docs.missingCount > 0 && ` · ${docs.missingCount} thiếu`}
                  </span>
                  <span aria-hidden="true" className="block h-1.5 overflow-hidden rounded-full bg-muted">
                    <span className="block h-full bg-[var(--status-success-fg)]" style={{ width: `${docs.totalCount ? (docs.approvedCount / docs.totalCount) * 100 : 0}%` }} />
                  </span>
                </span>
              ),
            },
            {
              header: "Khởi hành",
              sortValue: ({ departure }) => departure,
              width: "128px",
              className: "font-mono",
              cell: ({ order, days, rank }) => (
                <span className="block">
                  <span className="block">{formatDate(order.requestedDeparture)}</span>
                  {days !== null && (
                    <span className={cn("block text-muted-foreground", rank < 3 && days <= 7 && "font-medium text-destructive")}>
                      {days < 0 ? `Quá ${-days} ngày` : days === 0 ? "Hôm nay" : `Còn ${days} ngày`}
                    </span>
                  )}
                </span>
              ),
            },
            specialist
              ? { header: "Trạng thái đơn", sortValue: ({ order }) => ORDER_STATUS_META[order.status].label, width: "150px", cell: ({ order }) => <StatusBadge dot {...ORDER_STATUS_META[order.status]} className="whitespace-nowrap" /> }
              : { header: "Tiến độ", sortValue: ({ rank }) => rank, width: "132px", cell: ({ rank }) => <StatusBadge dot {...PROGRESS[rank]} className="whitespace-nowrap" /> },
            {
              header: "Thao tác",
              width: specialist ? "96px" : "64px",
              className: "font-medium text-[var(--status-info-fg)]",
              cell: ({ order }) => (!specialist ? "Chi tiết →" : order.status === "DOC_PROCESSING" ? "Thẩm định →" : order.status === "IN_TRANSIT" ? "Theo dõi →" : "Xem hồ sơ →"),
            },
          ]}
        />
      </div>
    </AuthGuard>
  );
}
