"use client";

import { useState } from "react";
import { AuthGuard } from "@/components/auth/auth-guard";
import { FilterBar } from "@/components/ui/filter-bar";
import { FilterSelect } from "@/components/ui/filter-select";
import { HorsePanel } from "@/components/ui/horse-panel";
import { ListTable } from "@/components/ui/list-table";
import { StaffHeader } from "@/components/ui/staff-header";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { HORSE_SEX_LABELS } from "@/lib/format";
import { managerService } from "@/services";

export default function HorsesPage() {
  const [keyword, setKeyword] = useState("");
  const [sex, setSex] = useState("");
  const [owner, setOwner] = useState("");
  const [picked, setPicked] = useState("");
  const { data, error, loading, reload } = useAsync(managerService.horses, "horses");
  // Đơn liên quan chỉ để thêm lối tắt trong hộp thoại, tải lỗi thì danh sách ngựa vẫn dùng được.
  const orders = useAsync(managerService.orderDocuments, "horse-orders");

  const all = data ?? [];
  const owners = [...new Set(all.map((horse) => horse.ownerName))].sort();
  const rows = all.filter(
    (horse) =>
      (!sex || horse.sex === sex) &&
      (!owner || horse.ownerName === owner) &&
      `${horse.name} ${horse.microchipNo} ${horse.passportNo ?? ""} ${horse.breed ?? ""}`.toLowerCase().includes(keyword.trim().toLowerCase()),
  );
  // Chưa chọn (hoặc con đang chọn bị lọc mất) thì hiện con đầu danh sách.
  const selected = rows.find((horse) => horse.id === picked) ?? rows[0];

  return (
    <AuthGuard allowedRoles={["TRANSPORT_SPECIALIST"]}>
      <div className={ui.LIST_PAGE}>
        <StaffHeader title="Tra cứu Hồ sơ Ngựa đua" description="Thông tin định danh và lưu ý sức khỏe của ngựa." />

        <FilterBar search={{ value: keyword, onChange: setKeyword, label: "Tìm ngựa", placeholder: "Tìm tên ngựa, mã chip, hộ chiếu, giống..." }}>
          <FilterSelect label="Giới tính" value={sex} onChange={setSex} allLabel="Tất cả" options={Object.entries(HORSE_SEX_LABELS).map(([value, label]) => ({ value, label }))} />
          <FilterSelect label="Chủ sở hữu" value={owner} onChange={setOwner} allLabel="Tất cả" options={owners.map((value) => ({ value, label: value }))} />
        </FilterBar>

        <div className="flex flex-col gap-2.5 lg:min-h-0 lg:flex-1 lg:flex-row">
          <div className="flex min-w-0 flex-1 flex-col lg:min-h-0">
            <ListTable
              rows={rows}
              rowKey={(horse) => horse.id}
              onRowClick={(horse) => setPicked(horse.id)}
              selectedKey={selected?.id}
              minWidth={680}
              noun="hồ sơ ngựa"
              loading={loading}
              error={error}
              onRetry={reload}
              emptyText="Không có ngựa nào phù hợp."
              columns={[
                {
                  header: "Tên ngựa & Giống",
                  sortValue: (horse) => horse.name,
                  width: "minmax(190px,1fr)",
                  className: "font-semibold",
                  cell: (horse) => [horse.name, horse.breed].filter(Boolean).join(" · "),
                },
                { header: "Mã chip", sortValue: (horse) => horse.microchipNo, width: "140px", className: "font-mono", cell: (horse) => horse.microchipNo },
                { header: "Chủ sở hữu", sortValue: (horse) => horse.ownerName, width: "170px", cell: (horse) => horse.ownerName },
                {
                  header: "Giới tính · Cân nặng",
                  sortValue: (horse) => horse.weightKg ?? -1,
                  width: "140px",
                  cell: (horse) => [horse.sex && HORSE_SEX_LABELS[horse.sex], horse.weightKg && `${horse.weightKg} kg`].filter(Boolean).join(" · ") || "—",
                },
              ]}
            />
          </div>
          {selected && <HorsePanel horse={selected} orders={(orders.data ?? []).map((row) => row.order).filter((order) => order.horses.some((h) => h.horseId === selected.id))} />}
        </div>
      </div>
    </AuthGuard>
  );
}
