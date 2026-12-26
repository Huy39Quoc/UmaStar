"use client";

import { useState } from "react";
import { Package, Plane, Truck } from "lucide-react";
import { AuthGuard } from "@/components/auth/auth-guard";
import { FilterBar } from "@/components/ui/filter-bar";
import { FilterSelect } from "@/components/ui/filter-select";
import { ListTable } from "@/components/ui/list-table";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { formatDateTime, VEHICLE_STATUS_META, VEHICLE_TYPE_LABELS } from "@/lib/format";
import { managerService } from "@/services";
import type { VehicleStatus, VehicleType } from "@/types/domain";

const TYPE_ICONS: Record<VehicleType, typeof Truck> = { HORSE_TRUCK: Truck, AIR_STALL: Plane, CRATE: Package };
// Sẵn sàng lên đầu vì đó là thứ cần tìm khi duyệt đơn.
const STATUS_RANK: Record<VehicleStatus, number> = { AVAILABLE: 0, IN_USE: 1, MAINTENANCE: 2 };


export default function VehiclesPage() {
  const [keyword, setKeyword] = useState("");
  const [status, setStatus] = useState<VehicleStatus | "">("");
  const { data, error, loading, reload } = useAsync(managerService.vehicles, "vehicles");
  const [type, setType] = useState("");
  const all = data ?? [];
  const countOf = (value: VehicleStatus) => all.filter((item) => item.status === value).length;
  const freeHorses = all.filter((item) => item.status === "AVAILABLE").reduce((sum, item) => sum + item.capacityHorses, 0);
  const summary = `${countOf("AVAILABLE")} sẵn sàng (chở được ${freeHorses} ngựa) · ${countOf("IN_USE")} đang vận hành · ${countOf("MAINTENANCE")} bảo trì`;
  const matched = all.filter(
    (item) =>
      (!type || item.vehicleType === type) &&
      (!status || item.status === status) &&
      `${item.codeOrPlate} ${item.carrierName ?? ""}`.toLowerCase().includes(keyword.trim().toLowerCase()),
  );
  const rows = [...matched].sort((a, b) => STATUS_RANK[a.status] - STATUS_RANK[b.status] || a.codeOrPlate.localeCompare(b.codeOrPlate));

  return (
    <AuthGuard allowedRoles={["LOGISTICS_MANAGER"]}>
      <div className={ui.LIST_PAGE}>
        <StaffHeader title="Phương tiện & Khoang chuyên dụng" description={summary} />

        <FilterBar search={{ value: keyword, onChange: setKeyword, label: "Tìm phương tiện", placeholder: "Tìm biển số, mã khoang, đơn vị vận hành..." }}>
          <FilterSelect
            label="Loại"
            value={type}
            onChange={setType}
            allLabel="Tất cả"
            options={Object.entries(VEHICLE_TYPE_LABELS).map(([value, label]) => ({ value, label }))}
          />
          <FilterSelect
            label="Trạng thái"
            value={status}
            onChange={(value) => setStatus(value as VehicleStatus | "")}
            allLabel={`Tất cả phương tiện (${data?.length ?? 0})`}
            options={Object.entries(VEHICLE_STATUS_META).map(([value, meta]) => ({ value, label: meta.label }))}
          />
        </FilterBar>

        <ListTable
          rows={rows}
          rowKey={(item) => item.id}
          minWidth={960}
          noun="phương tiện"
          loading={loading}
          error={error}
          onRetry={reload}
          emptyText="Không có phương tiện nào phù hợp."
          columns={[
            { header: "Mã / Biển số", sortValue: (v) => v.codeOrPlate, width: "156px", className: "font-mono font-medium", cell: (v) => v.codeOrPlate },
            { header: "Loại phương tiện", sortValue: (v) => VEHICLE_TYPE_LABELS[v.vehicleType], width: "184px", className: "font-medium",
              cell: (v) => {
              const Icon = TYPE_ICONS[v.vehicleType];
              return (
                <span className="flex items-center gap-2">
                  <Icon className="h-4 w-4 shrink-0 text-muted-foreground" aria-hidden="true" />
                  {VEHICLE_TYPE_LABELS[v.vehicleType]}
                </span>
              );
            },
          },
            { header: "Đơn vị vận hành", sortValue: (v) => v.carrierName ?? "", width: "minmax(160px,1fr)", className: "font-medium", cell: (v) => v.carrierName ?? "—" },
            { header: "Sức chứa", sortValue: (v) => v.capacityHorses, width: "109px", className: "font-mono font-medium", cell: (v) => `${v.capacityHorses} ngựa` },
            {
              header: "Trạng thái", sortValue: (v) => VEHICLE_STATUS_META[v.status].label,
              width: "150px",
              cell: (v) => <StatusBadge dot label={VEHICLE_STATUS_META[v.status].label} tone={VEHICLE_STATUS_META[v.status].tone} className="whitespace-nowrap" />,
            },
            { header: "Cập nhật gần nhất", sortValue: (v) => v.updatedAt, width: "169px", className: "font-mono text-muted-foreground", cell: (v) => formatDateTime(v.updatedAt) },
          ]}
        />
      </div>
    </AuthGuard>
  );
}
