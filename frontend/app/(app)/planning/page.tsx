"use client";

import { useState } from "react";
import { AuthGuard } from "@/components/auth/auth-guard";
import { FilterBar } from "@/components/ui/filter-bar";
import { FilterSelect } from "@/components/ui/filter-select";
import { ListTable } from "@/components/ui/list-table";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { formatDate, ORDER_STATUS_META } from "@/lib/format";
import { tripBadge } from "@/lib/trip-rules";
import { cn, downloadCsv } from "@/lib/utils";
import { managerService, tripService } from "@/services";

export default function PlanningPage() {
  const [keyword, setKeyword] = useState("");
  const [type, setType] = useState("");
  const [status, setStatus] = useState("");
  const { data, error, loading, reload } = useAsync(async () => {
    const [orders, trips] = await Promise.all([tripService.plannableOrders(), tripService.list()]);
    // Máy chủ chưa cho điều phối viên đọc hồ sơ; khi đó chỉ hiện trạng thái đơn.
    const documents = await Promise.all(orders.map((o) => managerService.documents(o.id).catch(() => null)));
    return orders.map((order, index) => ({
      order,
      documents: documents[index],
      trip: trips.find((t) => t.orderId === order.id && t.status !== "CANCELLED"),
    }));
  }, "planning");

  const rows = (data ?? [])
    .filter(
      ({ order }) =>
        (!type || order.transportType === type) &&
        (!status || order.status === status) &&
        `${order.orderCode} ${order.customerName} ${order.origin.cityName} ${order.destination.cityName}`
          .toLowerCase()
          .includes(keyword.trim().toLowerCase()),
    )
    .sort((a, b) => a.order.requestedDeparture.localeCompare(b.order.requestedDeparture));

  function exportRows() {
    downloadCsv("don-cho-lap-chuyen.csv", [
      ["Mã đơn", "Khách hàng", "Điểm đi", "Điểm đến", "Số ngựa", "Khởi hành", "Trạng thái đơn"],
      ...rows.map(({ order }) => [
        order.orderCode,
        order.customerName,
        order.origin.cityName,
        order.destination.cityName,
        order.horseCount,
        formatDate(order.requestedDeparture),
        ORDER_STATUS_META[order.status].label,
      ]),
    ]);
  }

  return (
    <AuthGuard allowedRoles={["FLEET_COORDINATOR"]}>
      <div className={ui.LIST_PAGE}>
        <StaffHeader title="Đơn chờ lập chuyến" description="Đơn đã duyệt và được giao cho bạn.">
          <button type="button" onClick={exportRows} disabled={!rows.length} className={cn(ui.HEADER_BUTTON, "disabled:opacity-50")}>
            Xuất danh sách
          </button>
        </StaffHeader>

        <FilterBar search={{ value: keyword, onChange: setKeyword, label: "Tìm đơn", placeholder: "Tìm mã đơn, khách hàng, tuyến đường..." }}>
          <FilterSelect
            label="Loại tuyến"
            value={type}
            onChange={setType}
            allLabel="Tất cả"
            options={[
              { value: "DOMESTIC", label: "Nội địa" },
              { value: "INTERNATIONAL", label: "Quốc tế" },
            ]}
          />
          <FilterSelect
            label="Hồ sơ"
            value={status}
            onChange={setStatus}
            allLabel="Tất cả"
            options={(["APPROVED", "DOC_PROCESSING", "READY"] as const).map((value) => ({ value, label: ORDER_STATUS_META[value].label }))}
          />
        </FilterBar>

        <ListTable
          rows={rows}
          rowKey={(row) => row.order.id}
          rowHref={(row) => `/planning/${row.order.id}`}
          minWidth={940}
          noun="đơn"
          loading={loading}
          error={error}
          onRetry={reload}
          emptyText="Không có đơn nào chờ lập chuyến."
          columns={[
            { header: "Mã đơn", sortValue: (r) => r.order.orderCode, width: "128px", className: "font-mono font-medium", cell: (r) => r.order.orderCode },
            {
              header: "Khách hàng & Tuyến",
              width: "minmax(220px,1fr)",
              cell: (r) => (
                <>
                  <span className="block font-semibold">{r.order.customerName}</span>
                  <span className="text-muted-foreground">
                    {r.order.origin.cityName} → {r.order.destination.cityName}
                  </span>
                </>
              ),
            },
            { header: "Số ngựa", sortValue: (r) => r.order.horseCount, width: "80px", className: "font-mono", cell: (r) => `${r.order.horseCount} ngựa` },
            {
              header: "Khởi hành",
              sortValue: (r) => r.order.requestedDeparture,
              width: "96px",
              className: "font-mono text-muted-foreground",
              cell: (r) => formatDate(r.order.requestedDeparture),
            },
            {
              header: "Hồ sơ pháp lý",
              width: "150px",
              cell: (r) => (
                <>
                  <StatusBadge dot {...ORDER_STATUS_META[r.order.status]} className="whitespace-nowrap" />
                  {r.documents && (
                    <span className="block text-muted-foreground">
                      {r.documents.totalCount ? `${r.documents.approvedCount}/${r.documents.totalCount} đạt` : "Không yêu cầu giấy tờ"}
                      {r.documents.rejectedCount > 0 && ` · ${r.documents.rejectedCount} bị trả`}
                    </span>
                  )}
                </>
              ),
            },
            {
              header: "Kế hoạch chuyến",
              width: "130px",
              cell: (r) => <StatusBadge dot {...(r.trip ? tripBadge(r.trip, false) : { label: "Chưa lập", tone: "neutral" as const })} className="whitespace-nowrap" />,
            },
            { header: "Thao tác", width: "95px", className: "font-medium", cell: (r) => (r.trip ? "Xem đơn →" : "Lập chuyến →") },
          ]}
        />
      </div>
    </AuthGuard>
  );
}
