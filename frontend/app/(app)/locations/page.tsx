"use client";

import { useState } from "react";
import "flag-icons/css/flag-icons.min.css";
import { AuthGuard } from "@/components/auth/auth-guard";
import { CityDialog } from "@/components/ui/city-dialog";
import { CountryDialog } from "@/components/ui/country-dialog";
import { FilterBar } from "@/components/ui/filter-bar";
import { FilterSelect } from "@/components/ui/filter-select";
import { ListTable } from "@/components/ui/list-table";
import { ConfirmDialog } from "@/components/ui/modal";
import { PillTabs } from "@/components/ui/pill-tabs";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { managerService } from "@/services";
import { toast } from "@/stores/toast-store";
import type { CityRecord, CountryRecord } from "@/types/manager";

type Tab = "countries" | "cities";
/** Hộp thoại đang mở: sửa / thêm (`record: null`) hoặc đổi trạng thái hoạt động. */
type Dialog =
  | { kind: "country"; record: CountryRecord | null }
  | { kind: "city"; record: CityRecord | null }
  | { kind: "toggle"; name: string; active: boolean; save: () => Promise<void> };

export default function LocationsPage() {
  const [tab, setTab] = useState<Tab>("countries");
  const [keyword, setKeyword] = useState("");
  const [filter, setFilter] = useState("");
  const [dialog, setDialog] = useState<Dialog | null>(null);
  const [busy, setBusy] = useState(false);
  const countries = useAsync(managerService.countries, "countries");
  const cities = useAsync(managerService.cities, "cities");

  const allCountries = countries.data ?? [];
  const allCities = cities.data ?? [];
  const match = (text: string) => text.toLowerCase().includes(keyword.trim().toLowerCase());
  const shownCountries = allCountries.filter(
    (c) => match(`${c.isoCode} ${c.name} ${c.nameVi ?? ""}`) && (!filter || String(c.active) === filter),
  );
  const shownCities = allCities.filter(
    (c) => match(`${c.name} ${c.nameVi ?? ""} ${c.timezone} ${c.countryName}`) && (!filter || c.countryId === filter),
  );

  function saved() {
    setDialog(null);
    countries.reload();
    cities.reload();
  }

  async function toggle(save: () => Promise<void>) {
    setBusy(true);
    try {
      await save();
      toast.success("Đã cập nhật");
      saved();
    } catch (cause) {
      toast.error("Không cập nhật được", cause instanceof Error ? cause.message : undefined);
    } finally {
      setBusy(false);
    }
  }

  const toggleCountry = ({ id, isoCode, name, nameVi, homeCountry, partner, active }: CountryRecord) =>
    setDialog({
      kind: "toggle",
      name: nameVi ?? name,
      active,
      save: () => managerService.saveCountry(id, { isoCode, name, nameVi, homeCountry, partner, active: !active }),
    });
  const toggleCity = ({ id, countryId, name, nameVi, region, timezone, hasAirport, active }: CityRecord) =>
    setDialog({
      kind: "toggle",
      name: nameVi ?? name,
      active,
      save: () => managerService.saveCity(id, { countryId, name, nameVi, region, timezone, hasAirport, active: !active }),
    });

  const badge = (active: boolean) => <StatusBadge dot label={active ? "Hoạt động" : "Tạm ẩn"} tone={active ? "success" : "neutral"} />;
  const actions = (active: boolean, onEdit: () => void, onToggle: () => void) => (
    <span className="flex justify-end gap-1.5">
      <button type="button" className={ui.ROW_BUTTON} onClick={onEdit}>
        Sửa
      </button>
      <button type="button" className={ui.ROW_BUTTON} onClick={onToggle}>
        {active ? "Tạm ẩn" : "Dùng lại"}
      </button>
    </span>
  );

  return (
    <AuthGuard allowedRoles={["LOGISTICS_MANAGER"]}>
      <div className={ui.LIST_PAGE}>
        <StaffHeader title="Quốc gia & Thành phố" description={`${allCountries.length} quốc gia · ${allCities.length} thành phố`}>
          <button type="button" className={ui.HEADER_BUTTON} onClick={() => setDialog({ kind: "city", record: null })}>
            + Thêm thành phố
          </button>
          <button type="button" className={ui.HEADER_BUTTON_PRIMARY} onClick={() => setDialog({ kind: "country", record: null })}>
            + Thêm quốc gia
          </button>
        </StaffHeader>

        <FilterBar
          tabs={
            <PillTabs
              value={tab}
              onChange={(value) => {
                setTab(value);
                setKeyword("");
                setFilter("");
              }}
              options={[
                { value: "countries", label: "Quốc gia", count: allCountries.length },
                { value: "cities", label: "Thành phố", count: allCities.length },
              ]}
            />
          }
          search={{
            value: keyword,
            onChange: setKeyword,
            label: "Tìm kiếm",
            placeholder: tab === "countries" ? "Tìm quốc gia, mã ISO..." : "Tìm thành phố, múi giờ, quốc gia...",
          }}
        >
          <FilterSelect
            label="Lọc"
            value={filter}
            onChange={setFilter}
            allLabel={tab === "countries" ? "Tất cả" : "Tất cả quốc gia"}
            options={
              tab === "countries"
                ? [
                    { value: "true", label: "Hoạt động" },
                    { value: "false", label: "Tạm ẩn" },
                  ]
                : allCountries.map((c) => ({ value: c.id, label: c.nameVi ?? c.name }))
            }
          />
        </FilterBar>

        {tab === "countries" ? (
          <ListTable
            key="countries"
            rows={shownCountries}
            rowKey={(row) => row.id}
            minWidth={900}
            noun="quốc gia"
            loading={countries.loading}
            error={countries.error}
            onRetry={countries.reload}
            emptyText="Không có quốc gia nào phù hợp."
            columns={[
              { header: "Mã ISO", sortValue: (row) => row.isoCode, width: "80px", className: "font-mono font-medium", cell: (row) => row.isoCode },
              {
                header: "Tên quốc gia",
                sortValue: (row) => row.nameVi ?? row.name,
                width: "minmax(220px,1fr)",
                cell: (row) => (
                  <span className="flex items-center gap-2.5">
                    {/* Cờ tra theo mã ISO; tên đã có chữ bên cạnh nên cờ chỉ để nhìn. */}
                    <span aria-hidden="true" className={`fi fi-${row.isoCode.toLowerCase()} shrink-0 rounded-[2px] border border-border-subtle !w-6 !leading-4`} />
                    <span className="block">
                      <span className="block font-semibold">{row.nameVi ?? row.name}</span>
                      <span className="text-muted-foreground">{row.name}</span>
                    </span>
                  </span>
                ),
              },
              {
                header: "Phân loại",
                sortValue: (row) => (row.homeCountry ? 0 : row.partner ? 1 : 2),
                width: "170px",
                className: "font-medium",
                cell: (row) => (row.homeCountry ? "Quốc gia gốc" : row.partner ? "Đối tác" : "Khác"),
              },
              {
                header: "Số thành phố",
                sortValue: (row) => allCities.filter((c) => c.countryId === row.id).length,
                width: "130px",
                className: "font-medium",
                cell: (row) => `${allCities.filter((c) => c.countryId === row.id).length} thành phố`,
              },
              { header: "Trạng thái", sortValue: (row) => Number(!row.active), width: "130px", cell: (row) => badge(row.active) },
              {
                header: "Thao tác",
                width: "160px",
                headerClassName: "text-right",
                cell: (row) => actions(row.active, () => setDialog({ kind: "country", record: row }), () => toggleCountry(row)),
              },
            ]}
          />
        ) : (
          <ListTable
            key="cities"
            rows={shownCities}
            rowKey={(row) => row.id}
            minWidth={940}
            noun="thành phố"
            loading={cities.loading}
            error={cities.error}
            onRetry={cities.reload}
            emptyText="Không có thành phố nào phù hợp."
            columns={[
              {
                header: "Thành phố",
                sortValue: (row) => row.nameVi ?? row.name,
                width: "minmax(160px,1fr)",
                cell: (row) => (
                  <span className="block">
                    <span className="block font-semibold">{row.nameVi ?? row.name}</span>
                    <span className="text-muted-foreground">{row.name}</span>
                  </span>
                ),
              },
              {
                header: "Quốc gia",
                sortValue: (row) => row.countryName,
                width: "150px",
                className: "font-medium",
                cell: (row) => allCountries.find((c) => c.id === row.countryId)?.nameVi ?? row.countryName,
              },
              { header: "Khu vực / Bang", sortValue: (row) => row.region ?? "", width: "130px", cell: (row) => row.region ?? "—" },
              { header: "Múi giờ", sortValue: (row) => row.timezone, width: "160px", className: "font-mono text-muted-foreground", cell: (row) => row.timezone },
              {
                header: "Sân bay",
                sortValue: (row) => Number(row.hasAirport),
                width: "110px",
                cell: (row) => <StatusBadge dot label={row.hasAirport ? "Có sân bay" : "Không có"} tone={row.hasAirport ? "success" : "neutral"} />,
              },
              { header: "Trạng thái", sortValue: (row) => Number(!row.active), width: "110px", cell: (row) => badge(row.active) },
              {
                header: "Thao tác",
                width: "160px",
                headerClassName: "text-right",
                cell: (row) => actions(row.active, () => setDialog({ kind: "city", record: row }), () => toggleCity(row)),
              },
            ]}
          />
        )}

        {dialog?.kind === "country" && <CountryDialog country={dialog.record} onClose={() => setDialog(null)} onSaved={saved} />}
        {dialog?.kind === "city" && <CityDialog city={dialog.record} countries={allCountries} onClose={() => setDialog(null)} onSaved={saved} />}
        {dialog?.kind === "toggle" && (
          <ConfirmDialog
            open
            onClose={() => setDialog(null)}
            onConfirm={() => toggle(dialog.save)}
            title={`${dialog.active ? "Tạm ẩn" : "Dùng lại"} ${dialog.name}?`}
            description={dialog.active ? "Địa điểm này sẽ không còn được chọn khi tạo đơn mới." : "Địa điểm này sẽ chọn lại được khi tạo đơn."}
            confirmLabel={dialog.active ? "Tạm ẩn" : "Dùng lại"}
            cancelLabel="Đóng"
            variant={dialog.active ? "destructive" : "primary"}
            loading={busy}
          />
        )}
      </div>
    </AuthGuard>
  );
}
