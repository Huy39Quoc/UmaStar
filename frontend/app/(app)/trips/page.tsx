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
import * as ui from "@/lib/figma-classes";
import { formatDateTime, VEHICLE_TYPE_LABELS } from "@/lib/format";
import { isStarted, tripBadge } from "@/lib/trip-rules";
import { managerService, tripService } from "@/services";

export default function TripsPage() {
  const [keyword, setKeyword] = useState("");
  const [type, setType] = useState("");
  const [status, setStatus] = useState("");
  const { data, error, loading, reload } = useAsync(async () => {
    const [trips, orders, incidents] = await Promise.all([tripService.list(), tripService.plannableOrders(), managerService.incidents()]);
    // Đơn đang chạy không còn trong danh sách chờ lập nên phải tra riêng.
    const route = new Map(orders.map((o) => [o.id, o]));
    return trips.map((trip) => ({
      trip,
      order: route.get(trip.orderId),
      badge: tripBadge(
        trip,
        incidents.some((i) => i.orderId === trip.orderId && i.tripSequenceNo === trip.sequenceNo && i.status !== "RESOLVED"),
      ),
    }));
  }, "trips");

  const all = data ?? [];
  const rows = all.filter(
    ({ trip, order, badge }) =>
      (!type || trip.vehicle.vehicleType === type) &&
      (!status || badge.label === status) &&
      `${trip.orderCode} ${order?.customerName ?? ""} ${trip.vehicle.codeOrPlate} ${trip.assignments.map((a) => a.fullName).join(" ")}`
        .toLowerCase()
        .includes(keyword.trim().toLowerCase()),
  );

  return (
    <AuthGuard allowedRoles={["FLEET_COORDINATOR"]}>
      <div className={ui.LIST_PAGE}>
        <StaffHeader title="Danh sách Chuyến vận chuyển" description="Kế hoạch đã lập và tiến độ từng chuyến.">
          <Link href="/planning" className={ui.HEADER_BUTTON_PRIMARY}>
            + Lập chuyến vận chuyển
          </Link>
        </StaffHeader>

        <FilterBar search={{ value: keyword, onChange: setKeyword, label: "Tìm chuyến", placeholder: "Tìm mã đơn, biển số, tài xế..." }}>
          <FilterSelect
            label="Loại phương tiện"
            value={type}
            onChange={setType}
            allLabel="Tất cả"
            options={Object.entries(VEHICLE_TYPE_LABELS).map(([value, label]) => ({ value, label }))}
          />
          <FilterSelect
            label="Trạng thái"
            value={status}
            onChange={setStatus}
            allLabel={`Tất cả (${all.length})`}
            options={[...new Set(all.map((row) => row.badge.label))].map((label) => ({ value: label, label }))}
          />
        </FilterBar>

        <ListTable
          rows={rows}
          rowKey={(row) => row.trip.id}
          rowHref={(row) => `/trips/${row.trip.id}${isStarted(row.trip.status) ? "/tracking" : ""}`}
          minWidth={960}
          noun="chuyến"
          loading={loading}
          error={error}
          onRetry={reload}
          emptyText="Chưa có chuyến nào phù hợp."
          columns={[
            {
              header: "Đơn & Chuyến",
              sortValue: (r) => r.trip.orderCode,
              width: "150px",
              cell: (r) => (
                <>
                  <span className="block font-mono font-semibold">{r.trip.orderCode}</span>
                  <span className="text-muted-foreground">Chuyến {r.trip.sequenceNo}</span>
                </>
              ),
            },
            {
              header: "Phương tiện",
              width: "170px",
              cell: (r) => (
                <>
                  <span className="block font-mono font-semibold">{r.trip.vehicle.codeOrPlate}</span>
                  <span className="text-muted-foreground">
                    {VEHICLE_TYPE_LABELS[r.trip.vehicle.vehicleType]} {r.trip.flightNumber}
                  </span>
                </>
              ),
            },
            { header: "Tổ hiện trường", width: "minmax(150px,1fr)", cell: (r) => r.trip.assignments.map((a) => a.fullName).join(" · ") || "Chưa phân công" },
            {
              header: "Xuất phát",
              sortValue: (r) => r.trip.plannedStart,
              width: "125px",
              className: "font-mono text-muted-foreground",
              cell: (r) => formatDateTime(r.trip.plannedStart),
            },
            {
              header: "Tiến độ",
              width: "80px",
              className: "font-mono",
              cell: (r) => `${r.trip.stops.filter((s) => s.actualArrival).length}/${r.trip.stops.length} mốc`,
            },
            { header: "Trạng thái", width: "130px", cell: (r) => <StatusBadge dot {...r.badge} className="whitespace-nowrap" /> },
            { header: "Thao tác", width: "115px", className: "font-medium whitespace-nowrap", cell: (r) => (isStarted(r.trip.status) ? "Theo dõi →" : r.trip.status === "PLANNED" ? "Lập kế hoạch →" : "Xem →") },
          ]}
        />
      </div>
    </AuthGuard>
  );
}
