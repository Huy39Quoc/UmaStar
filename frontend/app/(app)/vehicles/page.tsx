"use client";

import { useState } from "react";
import { Package, Plane, Truck } from "lucide-react";
import { AuthGuard } from "@/components/auth/auth-guard";
import { FilterBar } from "@/components/ui/filter-bar";
import { FilterSelect } from "@/components/ui/filter-select";
import { ConfirmDialog } from "@/components/ui/modal";
import { VehicleDialog } from "@/components/ui/vehicle-dialog";
import { ListTable } from "@/components/ui/list-table";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { formatDateTime, VEHICLE_STATUS_META, VEHICLE_TYPE_LABELS } from "@/lib/format";
import { managerService, tripService, vehicleService } from "@/services";
import { useAuthStore } from "@/stores";
import { toast } from "@/stores/toast-store";
import type { Vehicle, VehicleStatus, VehicleType } from "@/types/domain";
import type { VehicleInput } from "@/types/trip";

const TYPE_ICONS: Record<VehicleType, typeof Truck> = { HORSE_TRUCK: Truck, AIR_STALL: Plane, CRATE: Package };
// Sẵn sàng lên đầu vì đó là thứ cần tìm khi duyệt đơn.
const STATUS_RANK: Record<VehicleStatus, number> = { AVAILABLE: 0, IN_USE: 1, MAINTENANCE: 2 };


export default function VehiclesPage() {
  const [keyword, setKeyword] = useState("");
  const [status, setStatus] = useState<VehicleStatus | "">("");
  const { data, error, loading, reload } = useAsync(managerService.vehicles, "vehicles");
  const [type, setType] = useState("");
  const coordinator = useAuthStore((s) => s.user?.role === "FLEET_COORDINATOR");
  const trips = useAsync(async () => (coordinator ? tripService.list() : []), String(coordinator)).data ?? [];
  // "new" là thêm mới.
  const [editing, setEditing] = useState<Vehicle | "new" | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [busy, setBusy] = useState(false);
  const all = data ?? [];
  const usedBy = (id: string) => trips.find((t) => t.vehicle.id === id && t.status !== "CANCELLED" && t.status !== "DELIVERED");

  async function run(action: () => Promise<void>, message: string) {
    setBusy(true);
    try {
      await action();
      toast.success(message);
      setEditing(null);
      reload();
    } catch (cause) {
      toast.error("Không thực hiện được", cause instanceof Error ? cause.message : undefined);
    } finally {
      setBusy(false);
      setDeleting(false);
    }
  }

  const save = (input: VehicleInput) =>
    run(() => vehicleService.save(editing === "new" || !editing ? null : editing.id, input), "Đã lưu phương tiện");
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
    <AuthGuard allowedRoles={["LOGISTICS_MANAGER", "FLEET_COORDINATOR"]}>
      <div className={ui.LIST_PAGE}>
        <StaffHeader title="Phương tiện & Khoang chuyên dụng" description={summary}>
          {coordinator && (
            <button type="button" className={ui.HEADER_BUTTON_PRIMARY} onClick={() => setEditing("new")}>
              + Thêm phương tiện
            </button>
          )}
        </StaffHeader>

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
            ...(coordinator
              ? [
                  { header: "Đang dùng cho", width: "150px", className: "font-mono text-muted-foreground", cell: (v: Vehicle) => usedBy(v.id)?.orderCode ?? "Chưa phân chuyến" },
                  {
                    header: "Thao tác",
                    width: "70px",
                    cell: (v: Vehicle) => (
                      <button type="button" className="font-medium" onClick={() => setEditing(v)} aria-label={`Sửa ${v.codeOrPlate}`}>
                        Sửa →
                      </button>
                    ),
                  },
                ]
              : [{ header: "Cập nhật gần nhất", sortValue: (v: Vehicle) => v.updatedAt, width: "169px", className: "font-mono text-muted-foreground", cell: (v: Vehicle) => formatDateTime(v.updatedAt) }]),
          ]}
        />
        {editing && (
          <VehicleDialog
            vehicle={editing === "new" ? undefined : editing}
            busy={busy}
            onClose={() => setEditing(null)}
            onSave={save}
            onDelete={() => setDeleting(true)}
          />
        )}
        <ConfirmDialog
          open={deleting && editing !== "new" && !!editing}
          onClose={() => setDeleting(false)}
          title="Xóa phương tiện"
          description={editing && editing !== "new" ? `${editing.codeOrPlate} sẽ bị xóa hẳn.` : ""}
          confirmLabel="Xóa phương tiện"
          loading={busy}
          onConfirm={async () => {
            if (editing && editing !== "new") await run(() => vehicleService.remove(editing.id), "Đã xóa phương tiện");
          }}
        />
      </div>
    </AuthGuard>
  );
}
