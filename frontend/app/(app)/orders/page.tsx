"use client";

import { useState } from "react";
import { AuthGuard } from "@/components/auth/auth-guard";
import { FilterBar } from "@/components/ui/filter-bar";
import { FilterSelect } from "@/components/ui/filter-select";
import { ListTable } from "@/components/ui/list-table";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync, useDebounce } from "@/hooks";
import { formatCurrency, formatDate, ORDER_STATUS_META } from "@/lib/format";
import * as ui from "@/lib/figma-classes";
import { cn, downloadCsv } from "@/lib/utils";
import { managerService, orderService } from "@/services";
import type { OrderPlace, OrderStatus, TransportType } from "@/types/domain";

const PAGE_SIZE = 7;
export default function OrdersPage() {
  const [keyword, setKeyword] = useState("");
  const [status, setStatus] = useState<OrderStatus | "">("");
  const [transportType, setTransportType] = useState<TransportType | "">("");
  const [departureFrom, setDepartureFrom] = useState("");
  const [sort, setSort] = useState("createdAt,desc");
  const [page, setPage] = useState(0);
  const debounced = useDebounce(keyword, 300);
  const { data, error, loading, reload } = useAsync(
    () =>
      orderService.search({
        keyword: debounced,
        status: status || undefined,
        transportType: transportType || undefined,
        departureFrom: departureFrom || undefined,
        sort,
        page,
        size: PAGE_SIZE,
      }),
    [debounced, status, transportType, departureFrom, sort, page].join("|"),
  );
  const countries = useAsync(managerService.countries, "countries").data ?? [];
  const rows = data?.content ?? [];
  const placeName = (place: OrderPlace) =>
    `${place.cityName} (${countries.find((c) => c.id === place.countryId)?.isoCode ?? place.countryName})`;

  function filter(change: () => void) {
    change();
    setPage(0);
  }

  function exportRows() {
    downloadCsv("don-van-chuyen.csv", [
      ["Mã đơn", "Khách hàng", "Điểm đi", "Điểm đến", "Số ngựa", "Khởi hành", "Báo giá", "Trạng thái"],
      ...rows.map((o) => [
        o.orderCode,
        o.customerName,
        placeName(o.origin),
        placeName(o.destination),
        o.horseCount,
        formatDate(o.requestedDeparture),
        o.quotedPrice ?? "",
        ORDER_STATUS_META[o.status].label,
      ]),
    ]);
  }

  return (
    <AuthGuard allowedRoles={["LOGISTICS_MANAGER"]}>
      <div className={ui.LIST_PAGE}>
        <StaffHeader
          title="Danh sách Đơn vận chuyển"
          description="Theo dõi yêu cầu vận chuyển trong nước & quốc tế. Nhấn vào từng dòng đơn để xem chi tiết, báo giá và phê duyệt."
        >
          <button type="button" onClick={exportRows} disabled={rows.length === 0} className={cn(ui.HEADER_BUTTON, "disabled:opacity-50")}>
            Xuất danh sách
          </button>
        </StaffHeader>

        <FilterBar
          search={{ value: keyword, onChange: (value) => filter(() => setKeyword(value)), label: "Tìm đơn", placeholder: "Tìm mã đơn, CLB, tên ngựa, mã chip..." }}
        >
          <FilterSelect
            label="Trạng thái"
            value={status}
            onChange={(value) => filter(() => setStatus(value as OrderStatus | ""))}
            allLabel="Tất cả"
            options={Object.entries(ORDER_STATUS_META).map(([value, meta]) => ({ value, label: meta.label }))}
          />
          <FilterSelect
            label="Loại hình"
            value={transportType}
            onChange={(value) => filter(() => setTransportType(value as TransportType | ""))}
            allLabel="Tất cả"
            options={[
              { value: "DOMESTIC", label: "Nội địa" },
              { value: "INTERNATIONAL", label: "Quốc tế" },
            ]}
            className="sm:w-[165px]"
          />
          <label className={cn(ui.CONTROL, "flex w-full items-center gap-2 sm:w-[180px]")}>
            <span className="whitespace-nowrap font-medium">Đi từ</span>
            <input
              type="date"
              value={departureFrom}
              onChange={(e) => filter(() => setDepartureFrom(e.target.value))}
              className="min-w-0 flex-1 bg-transparent"
            />
          </label>
        </FilterBar>

        <ListTable
          rows={rows}
          rowKey={(order) => order.id}
          rowHref={(order) => `/orders/${order.id}`}
          minWidth={940}
          noun="đơn"
          loading={loading}
          error={error}
          onRetry={reload}
          emptyText="Không có đơn nào phù hợp."
          serverSort={{ value: sort, onChange: (value) => filter(() => setSort(value)) }}
          paging={{ page, totalPages: data?.totalPages ?? 1, total: data?.totalElements ?? 0, onChange: setPage }}
          columns={[
            { header: "Mã đơn", sortKey: "orderCode", width: "128px", className: "font-mono font-medium", cell: (o) => o.orderCode },
            {
              header: "Khách hàng, Tuyến & Loại",
              width: "minmax(220px,1fr)",
              className: "font-medium",
              cell: (o) => `${o.customerName} · ${placeName(o.origin)} → ${placeName(o.destination)}`,
            },
            { header: "Số ngựa", width: "83px", className: "font-mono", cell: (o) => `${String(o.horseCount).padStart(2, "0")} ngựa` },
            { header: "Khởi hành", sortKey: "requestedDeparture", width: "96px", className: "font-mono text-muted-foreground", cell: (o) => formatDate(o.requestedDeparture) },
            {
              header: "Báo giá",
              width: "107px",
              className: "font-medium",
              cell: (o) =>
                o.quotedPrice === null ? "Chưa báo giá" : <span className="font-mono">{formatCurrency(o.quotedPrice, o.currency ?? "USD")}</span>,
            },
            { header: "Trạng thái", sortKey: "status", width: "130px", cell: (o) => <StatusBadge dot {...ORDER_STATUS_META[o.status]} className="whitespace-nowrap" /> },
            { header: "Thao tác", width: "71px", className: "font-medium", cell: () => "Chi tiết →" },
          ]}
        />
      </div>
    </AuthGuard>
  );
}
