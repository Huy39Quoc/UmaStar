"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { AuthGuard } from "@/components/auth/auth-guard";
import { FilterBar } from "@/components/ui/filter-bar";
import { FilterSelect } from "@/components/ui/filter-select";
import { IncidentReportDialog } from "@/components/ui/incident-report-dialog";
import { ListTable } from "@/components/ui/list-table";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import {
  CHANGE_STATUS_META,
  formatCurrency,
  formatDateTime,
  INCIDENT_STATUS_META,
  INCIDENT_TYPE_LABELS,
  SEVERITY_META,
} from "@/lib/format";
import { isStarted } from "@/lib/trip-rules";
import { managerService, tripService } from "@/services";
import { useAuthStore } from "@/stores";
import { toast } from "@/stores/toast-store";
import type { IncidentInput } from "@/types/manager";
import type { Trip } from "@/types/trip";

const SEVERITY_RANK = { LOW: 0, MEDIUM: 1, HIGH: 2, CRITICAL: 3 };
const STATUS_RANK = { OPEN: 1, HANDLING: 2, RESOLVED: 3 };
const toOptions = (meta: Record<string, { label: string }>) =>
  Object.entries(meta).map(([value, item]) => ({ value, label: item.label }));

export default function IncidentsPage() {
  const [keyword, setKeyword] = useState("");
  const [status, setStatus] = useState("");
  const [severity, setSeverity] = useState("");
  const [type, setType] = useState("");
  const router = useRouter();
  const coordinator = useAuthStore((s) => s.user?.role === "FLEET_COORDINATOR");
  const [running, setRunning] = useState<Trip[] | null>(null);
  const [busy, setBusy] = useState(false);

  async function openReport() {
    try {
      const trips = await tripService.list();
      // Chỉ chuyến đã xuất phát và chưa tới đích mới báo được sự cố.
      setRunning(trips.filter((trip) => isStarted(trip.status) && trip.status !== "DELIVERED"));
    } catch (cause) {
      toast.error("Không tải được chuyến", cause instanceof Error ? cause.message : undefined);
    }
  }

  async function report(trip: Trip, input: IncidentInput, horseName: string | null) {
    setBusy(true);
    try {
      const id = await managerService.reportIncident(trip, input, horseName);
      toast.success("Đã báo sự cố");
      router.push(`/incidents/${id}`);
    } catch (cause) {
      toast.error("Không gửi được", cause instanceof Error ? cause.message : undefined);
      setBusy(false);
    }
  }
  const { data, error, loading, reload } = useAsync(
    () => Promise.all([managerService.incidents(), managerService.routeChanges()]),
    "incidents",
  );
  const [incidents = [], changes = []] = data ?? [];

  // Máy chủ trả đề xuất mới nhất trước, nên phần tử đầu tiên là đề xuất hiện hành.
  const all = incidents.map((item) => ({ ...item, change: changes.find((c) => c.incidentId === item.id) }));
  const waiting = all.filter((item) => item.change?.status === "PENDING").length;
  // Mặc định: việc chờ duyệt lên đầu, rồi mới báo cáo, đang xử lý, đã xong; mới hơn đứng trước.
  const rank = (item: (typeof all)[number]) => (item.change?.status === "PENDING" ? 0 : STATUS_RANK[item.status]);
  const rows = all
    .filter(
      (item) =>
        (!status || (status === "PENDING" ? item.change?.status === "PENDING" : item.status === status)) &&
        (!severity || item.severity === severity) &&
        (!type || item.incidentType === type) &&
        `${item.id} ${item.orderCode} ${item.description}`.toLowerCase().includes(keyword.trim().toLowerCase()),
    )
    .sort((a, b) => rank(a) - rank(b) || b.reportedAt.localeCompare(a.reportedAt));

  return (
    <AuthGuard allowedRoles={["LOGISTICS_MANAGER", "FLEET_COORDINATOR"]}>
      <div className={ui.LIST_PAGE}>
        <StaffHeader
          title="Sự cố & Đổi lộ trình khẩn cấp"
          description={`${waiting} đề xuất đổi lộ trình đang chờ ${coordinator ? "Manager" : "bạn"} duyệt`}
        >
          {coordinator && (
            <button type="button" className={ui.HEADER_BUTTON_PRIMARY} onClick={() => void openReport()}>
              + Báo cáo sự cố
            </button>
          )}
        </StaffHeader>

        <FilterBar search={{ value: keyword, onChange: setKeyword, label: "Tìm sự cố", placeholder: "Tìm mã sự cố, đơn hàng, mô tả..." }}>
          <FilterSelect
            label="Trạng thái"
            className="sm:w-[210px]"
            value={status}
            onChange={setStatus}
            allLabel={`Tất cả (${incidents.length})`}
            options={[{ value: "PENDING", label: `${coordinator ? "Chờ duyệt" : "Chờ tôi duyệt"} (${waiting})` }, ...toOptions(INCIDENT_STATUS_META)]}
          />
          <FilterSelect label="Mức độ" value={severity} onChange={setSeverity} allLabel="Tất cả" options={toOptions(SEVERITY_META)} className="sm:w-[170px]" />
          <FilterSelect
            label="Loại"
            value={type}
            onChange={setType}
            allLabel="Tất cả"
            options={Object.entries(INCIDENT_TYPE_LABELS).map(([value, label]) => ({ value, label }))}
            className="sm:w-[190px]"
          />
        </FilterBar>

        <ListTable
          rows={rows}
          rowKey={(item) => item.id}
          rowHref={(item) => `/incidents/${item.id}`}
          minWidth={960}
          noun="sự cố"
          loading={loading}
          error={error}
          onRetry={reload}
          emptyText="Không có sự cố nào phù hợp."
          columns={[
            { header: "Mã sự cố", sortValue: (i) => i.id, width: "70px", className: "font-mono font-medium", cell: (i) => i.id.slice(0, 8).toUpperCase() },
            { header: "Đơn & Chặng", sortValue: (i) => `${i.orderCode} ${i.tripSequenceNo}`, width: "168px", className: "font-medium", cell: (i) => `${i.orderCode} · Chặng ${i.tripSequenceNo}` },
            { header: "Loại sự cố", sortValue: (i) => INCIDENT_TYPE_LABELS[i.incidentType], width: "108px", className: "font-medium", cell: (i) => INCIDENT_TYPE_LABELS[i.incidentType] },
            { header: "Mức độ", sortValue: (i) => SEVERITY_RANK[i.severity], width: "92px", cell: (i) => <StatusBadge {...SEVERITY_META[i.severity]} className="whitespace-nowrap" /> },
            {
              header: "Đề xuất đổi lộ trình",
              sortValue: (i) => i.change?.extraCost ?? -1,
              width: "minmax(190px,1fr)",
              cell: ({ change }) =>
                change ? (
                  <span className="flex flex-wrap items-center gap-2">
                    <StatusBadge dot {...CHANGE_STATUS_META[change.status]} className="whitespace-nowrap" />
                    <span className="text-muted-foreground">
                      {change.newRouteSummary} (+{formatCurrency(change.extraCost)})
                    </span>
                  </span>
                ) : (
                  <span className="text-muted-foreground">Không đổi lộ trình</span>
                ),
            },
            { header: "Thời gian báo", sortValue: (i) => i.reportedAt, width: "104px", className: "font-mono", cell: (i) => formatDateTime(i.reportedAt) },
            { header: "Trạng thái", sortValue: (i) => STATUS_RANK[i.status], width: "114px", cell: (i) => <StatusBadge dot {...INCIDENT_STATUS_META[i.status]} className="whitespace-nowrap" /> },
            { header: "Thao tác", width: "60px", className: "font-medium text-[var(--status-info-fg)]", cell: () => "Chi tiết →" },
          ]}
        />
        {running && <IncidentReportDialog trips={running} busy={busy} onClose={() => setRunning(null)} onSave={report} />}
      </div>
    </AuthGuard>
  );
}
