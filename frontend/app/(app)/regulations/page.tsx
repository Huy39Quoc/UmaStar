"use client";

import { useState } from "react";
import { AuthGuard } from "@/components/auth/auth-guard";
import { FilterBar } from "@/components/ui/filter-bar";
import { FilterSelect } from "@/components/ui/filter-select";
import { ListTable } from "@/components/ui/list-table";
import { CountryFlag } from "@/components/ui/country-flag";
import { ConfirmDialog } from "@/components/ui/modal";
import { RegulationDialog } from "@/components/ui/regulation-dialog";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { DOC_TYPE_LABELS, formatDate, REQUIREMENT_TYPE_LABELS } from "@/lib/format";
import { hasDuplicate, REGULATIONS_CHANGED } from "@/lib/regulation-rules";
import { managerService } from "@/services";
import { toast } from "@/stores/toast-store";
import type { Regulation } from "@/types/domain";

/** Hộp thoại đang mở: thêm (`record: null`) / sửa, hoặc đổi trạng thái áp dụng. */
type Dialog = { kind: "form"; record: Regulation | null } | { kind: "toggle"; record: Regulation };

const place = (row: Regulation) => `${row.countryIsoCode} · ${row.cityName ?? "Toàn quốc"}`;
const docs = (row: Regulation) => row.requiredDocTypes.map((type) => DOC_TYPE_LABELS[type]).join(", ");

export default function RegulationsPage() {
  const [keyword, setKeyword] = useState("");
  const [country, setCountry] = useState("");
  const [type, setType] = useState("");
  const [status, setStatus] = useState("");
  const [dialog, setDialog] = useState<Dialog | null>(null);
  const [busy, setBusy] = useState(false);
  const { data, error, loading, reload } = useAsync(managerService.allRegulations, "regulations");
  const places = useAsync(managerService.placeCountries, "place-countries");

  const all = data ?? [];
  // Quy định chỉ kèm tên quốc tế nên tra tên tiếng Việt theo danh mục quốc gia.
  const countries = [...new Map(all.map((row) => [row.countryId, places.data?.find((c) => c.id === row.countryId)?.nameVi ?? row.countryName]))];
  const rows = all.filter(
    (row) =>
      (!country || row.countryId === country) &&
      (!type || row.requirementType === type) &&
      (!status || String(row.active) === status) &&
      `${row.countryName} ${row.countryIsoCode} ${row.cityName ?? ""} ${row.checkpointName ?? ""} ${row.description ?? ""}`
        .toLowerCase()
        .includes(keyword.trim().toLowerCase()),
  );

  function saved() {
    setDialog(null);
    reload();
    window.dispatchEvent(new Event(REGULATIONS_CHANGED));
  }

  async function toggle(record: Regulation) {
    setBusy(true);
    try {
      if (record.active) await managerService.deactivateRegulation(record.id);
      else await managerService.saveRegulation(record.id, { ...record, active: true });
      toast.success(record.active ? "Đã ngừng áp dụng" : "Đã áp dụng lại");
      saved();
    } catch (cause) {
      toast.error("Không cập nhật được", cause instanceof Error ? cause.message : undefined);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthGuard allowedRoles={["TRANSPORT_SPECIALIST"]}>
      <div className={ui.LIST_PAGE}>
        <StaffHeader title="Quản lý Quy định Quốc gia" description="Yêu cầu y tế, kiểm dịch và hải quan theo quốc gia hoặc cửa khẩu.">
          <button type="button" className={ui.HEADER_BUTTON_PRIMARY} onClick={() => setDialog({ kind: "form", record: null })}>
            + Thêm quy định
          </button>
        </StaffHeader>

        <FilterBar search={{ value: keyword, onChange: setKeyword, label: "Tìm quy định", placeholder: "Tìm quốc gia, thành phố, mô tả..." }}>
          <FilterSelect className="sm:w-[190px]" label="Quốc gia" value={country} onChange={setCountry} allLabel="Tất cả" options={countries.map(([value, label]) => ({ value, label }))} />
          <FilterSelect
            className="sm:w-[190px]"
            label="Loại"
            value={type}
            onChange={setType}
            allLabel="Tất cả"
            options={Object.entries(REQUIREMENT_TYPE_LABELS).map(([value, label]) => ({ value, label }))}
          />
          <FilterSelect
            className="sm:w-[190px]"
            label="Trạng thái"
            value={status}
            onChange={setStatus}
            allLabel="Tất cả"
            options={[
              { value: "true", label: "Đang áp dụng" },
              { value: "false", label: "Ngừng áp dụng" },
            ]}
          />
        </FilterBar>

        <ListTable
          rows={rows}
          rowKey={(row) => row.id}
          minWidth={960}
          noun="quy định"
          loading={loading}
          error={error}
          onRetry={reload}
          emptyText="Không có quy định nào phù hợp."
          columns={[
            {
              header: "Quốc gia / Cửa khẩu",
              sortValue: place,
              width: "minmax(180px,1fr)",
              cell: (row) => (
                <span className="block">
                  <span className="block font-semibold">
                    <CountryFlag iso={row.countryIsoCode} />
                    {place(row)}
                  </span>
                  {row.checkpointName && <span className="block text-muted-foreground">{row.checkpointName}</span>}
                </span>
              ),
            },
            { header: "Loại yêu cầu", sortValue: (row) => REQUIREMENT_TYPE_LABELS[row.requirementType], width: "110px", className: "font-medium", cell: (row) => REQUIREMENT_TYPE_LABELS[row.requirementType] },
            { header: "Giấy tờ bắt buộc", width: "minmax(220px,1.3fr)", cell: docs },
            { header: "Cách ly", sortValue: (row) => row.quarantineDays ?? -1, width: "90px", className: "font-mono", cell: (row) => (row.quarantineDays === null ? "—" : `${row.quarantineDays} ngày`) },
            { header: "Hiệu lực", sortValue: (row) => row.effectiveDate ?? "", width: "106px", className: "font-mono", cell: (row) => (row.effectiveDate ? formatDate(row.effectiveDate) : "—") },
            {
              header: "Trạng thái",
              sortValue: (row) => Number(!row.active),
              width: "132px",
              cell: (row) => <StatusBadge dot label={row.active ? "Đang áp dụng" : "Ngừng áp dụng"} tone={row.active ? "success" : "neutral"} className="whitespace-nowrap" />,
            },
            {
              header: "Thao tác",
              width: "170px",
              headerClassName: "text-right",
              cell: (row) => (
                <span className="flex justify-end gap-1.5">
                  <button type="button" className={ui.ROW_BUTTON} onClick={() => setDialog({ kind: "form", record: row })}>
                    Sửa
                  </button>
                  <button type="button" className={ui.ROW_BUTTON} onClick={() => setDialog({ kind: "toggle", record: row })}>
                    {row.active ? "Ngừng" : "Áp dụng lại"}
                  </button>
                </span>
              ),
            },
          ]}
        />

        {dialog?.kind === "form" && <RegulationDialog regulation={dialog.record} existing={all} onClose={() => setDialog(null)} onSaved={saved} />}
        {dialog?.kind === "toggle" && (
          <ConfirmDialog
            open
            onClose={() => setDialog(null)}
            onConfirm={() => toggle(dialog.record)}
            title={`${dialog.record.active ? "Ngừng áp dụng" : "Áp dụng lại"} quy định ${place(dialog.record)}?`}
            description={
              dialog.record.active
                ? "Khách hàng sẽ không còn thấy quy định này."
                : hasDuplicate(all, dialog.record)
                  ? "Đang có quy định khác cùng nơi áp dụng và loại yêu cầu."
                  : "Khách hàng sẽ thấy lại quy định này."
            }
            confirmLabel={dialog.record.active ? "Ngừng áp dụng" : "Áp dụng lại"}
            cancelLabel="Đóng"
            variant={dialog.record.active ? "destructive" : "primary"}
            loading={busy}
          />
        )}
      </div>
    </AuthGuard>
  );
}
