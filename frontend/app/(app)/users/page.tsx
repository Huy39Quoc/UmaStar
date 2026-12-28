"use client";

import { useState } from "react";
import { AuthGuard } from "@/components/auth/auth-guard";
import { FilterBar } from "@/components/ui/filter-bar";
import { FilterSelect } from "@/components/ui/filter-select";
import { ListTable } from "@/components/ui/list-table";
import { ConfirmDialog } from "@/components/ui/modal";
import { UserDialog } from "@/components/ui/user-dialog";
import { HorsePanel } from "@/components/ui/horse-panel";
import { CustomerDrawer } from "@/components/ui/customer-drawer";
import { PillTabs } from "@/components/ui/pill-tabs";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { formatDate, formatDateTime, HORSE_SEX_LABELS, ROLE_LABELS, USER_STATUS_META } from "@/lib/format";
import { managerService } from "@/services";
import { useAuthStore } from "@/stores";
import { toast } from "@/stores/toast-store";
import type { UserStatus } from "@/types/domain";
import type { Customer } from "@/types/manager";

type Tab = "staff" | "customers" | "horses";


export default function UsersPage() {
  const me = useAuthStore((s) => s.user?.id);
  const [tab, setTab] = useState<Tab>("staff");
  const [keyword, setKeyword] = useState("");
  const [role, setRole] = useState("");
  const [selected, setSelected] = useState<Customer | null>(null);
  const [pickedHorse, setPickedHorse] = useState("");
  const [creating, setCreating] = useState(false);
  const [pending, setPending] = useState<{ id: string; name: string; status: "INACTIVE" | "LOCKED" } | null>(null);
  const [busy, setBusy] = useState(false);
  const users = useAsync(managerService.users, "users");
  const customers = useAsync(managerService.customers, "customers");
  const horses = useAsync(managerService.horses, "horses");

  const match = (text: string) => text.toLowerCase().includes(keyword.trim().toLowerCase());
  const staff = (users.data ?? []).filter((u) => u.role !== "CUSTOMER");
  const horsesOf = (name: string) => (horses.data ?? []).filter((h) => h.ownerName === name);

  const horseRows = (horses.data ?? []).filter((h) => match(`${h.name} ${h.microchipNo} ${h.passportNo ?? ""} ${h.ownerName}`));
  // Chưa chọn (hoặc con đang chọn bị lọc mất) thì hiện con đầu danh sách.
  const horse = horseRows.find((h) => h.id === pickedHorse) ?? horseRows[0];

  async function setStatus(id: string, status: UserStatus) {
    setBusy(true);
    try {
      await managerService.setUserStatus(id, status);
      toast.success("Đã cập nhật trạng thái tài khoản");
      users.reload();
    } catch (cause) {
      toast.error("Không cập nhật được", cause instanceof Error ? cause.message : undefined);
    } finally {
      setBusy(false);
      setPending(null);
    }
  }

  return (
    <AuthGuard allowedRoles={["LOGISTICS_MANAGER"]}>
      <div className={ui.LIST_PAGE}>
        <StaffHeader
          title="Nhân sự, Khách hàng & Ngựa đua"
          description={`${staff.length} nhân sự · ${customers.data?.length ?? 0} khách hàng · ${horses.data?.length ?? 0} ngựa đua`}
        >
          <button type="button" className={ui.HEADER_BUTTON_PRIMARY} onClick={() => setCreating(true)}>
            + Tạo tài khoản nhân viên
          </button>
        </StaffHeader>

        <FilterBar
          tabs={
            <PillTabs
              value={tab}
              onChange={(value) => {
                setTab(value);
                setKeyword("");
                setRole("");
              }}
              options={[
                { value: "staff", label: "Nhân sự nội bộ", count: staff.length },
                { value: "customers", label: "Khách hàng (CLB)", count: customers.data?.length ?? 0 },
                { value: "horses", label: "Ngựa đua", count: horses.data?.length ?? 0 },
              ]}
            />
          }
          search={{
            value: keyword,
            onChange: setKeyword,
            label: "Tìm kiếm",
            placeholder: tab === "horses" ? "Tìm tên ngựa, mã chip, hộ chiếu, chủ..." : "Tìm họ tên, email, số điện thoại...",
          }}
        >
          {tab === "staff" && (
            <FilterSelect
              label="Lọc"
              value={role}
              onChange={setRole}
              allLabel={`Tất cả nhân sự (${staff.length})`}
              options={Object.entries(ROLE_LABELS)
                .filter(([value]) => value !== "CUSTOMER")
                .map(([value, label]) => ({ value, label }))}
            />
          )}
        </FilterBar>

        {tab === "staff" && (
          <ListTable
            key="staff"
            rows={staff.filter((u) => (!role || u.role === role) && match(`${u.fullName} ${u.email} ${u.phone ?? ""}`))}
            rowKey={(row) => row.id}
            minWidth={1090}
            noun="nhân sự"
            loading={users.loading}
            error={users.error}
            onRetry={users.reload}
            emptyText="Không có nhân sự nào phù hợp."
            columns={[
              {
                header: "Nhân sự",
                sortValue: (row) => row.fullName,
                width: "minmax(190px,1fr)",
                cell: (row) => (
                  <span className="block">
                    <span className="block font-semibold">{row.fullName}</span>
                    <span className="block font-mono text-muted-foreground">{row.email}</span>
                    {!row.emailVerified && <span className="block text-[var(--status-warning-fg)]">Email chưa xác minh</span>}
                  </span>
                ),
              },
              { header: "Điện thoại", width: "112px", className: "font-mono", cell: (row) => row.phone ?? "—" },
              { header: "Vai trò", sortValue: (row) => ROLE_LABELS[row.role], width: "200px", className: "font-medium", cell: (row) => ROLE_LABELS[row.role] },
              { header: "Ngày tạo", sortValue: (row) => row.createdAt, width: "96px", className: "font-mono text-muted-foreground", cell: (row) => formatDate(row.createdAt) },
              {
                header: "Đăng nhập cuối",
                sortValue: (row) => row.lastLoginAt ?? "",
                width: "122px",
                className: "font-mono text-muted-foreground",
                cell: (row) => (row.lastLoginAt ? formatDateTime(row.lastLoginAt) : "Chưa đăng nhập"),
              },
              {
                header: "Trạng thái",
                sortValue: (row) => USER_STATUS_META[row.status].label,
                width: "116px",
                cell: (row) => <StatusBadge dot label={USER_STATUS_META[row.status].label} tone={USER_STATUS_META[row.status].tone} className="whitespace-nowrap" />,
              },
              {
                header: "Thao tác",
                width: "184px",
                cell: (row) =>
                  row.id === me ? (
                    <span className="font-medium text-muted-foreground">Tài khoản của bạn</span>
                  ) : (
                    <span className="flex gap-1.5">
                      {row.status === "ACTIVE" ? (
                        <button type="button" className={ui.ROW_BUTTON} onClick={() => setPending({ id: row.id, name: row.fullName, status: "INACTIVE" })}>
                          Vô hiệu hóa
                        </button>
                      ) : (
                        <button type="button" className={ui.ROW_BUTTON_PRIMARY} disabled={busy} onClick={() => void setStatus(row.id, "ACTIVE")}>
                          Kích hoạt lại
                        </button>
                      )}
                      {row.status !== "LOCKED" && (
                        <button type="button" className={ui.ROW_BUTTON_DANGER} onClick={() => setPending({ id: row.id, name: row.fullName, status: "LOCKED" })}>
                          Khóa
                        </button>
                      )}
                    </span>
                  ),
              },
            ]}
          />
        )}
        {tab === "customers" && (
          <ListTable
            key="customers"
            rows={(customers.data ?? []).filter((c) => match(`${c.organizationName} ${c.fullName} ${c.email} ${c.phone ?? ""}`))}
            rowKey={(row) => row.id}
            minWidth={920}
            noun="khách hàng"
            loading={customers.loading}
            error={customers.error}
            onRetry={customers.reload}
            emptyText="Không có khách hàng nào phù hợp."
            columns={[
              {
                header: "Khách hàng & Liên hệ", sortValue: (row) => row.organizationName,
                width: "minmax(280px,1fr)",
                cell: (row) => (
                  <span className="block">
                    <span className="block font-semibold">{row.organizationName}</span>
                    <span className="font-mono text-muted-foreground">{[row.email, row.phone].filter(Boolean).join(" · ")}</span>
                  </span>
                ),
              },
              { header: "Loại hình", sortValue: (row) => row.customerType, width: "130px", cell: (row) => <StatusBadge dot label={row.customerType === "CLUB" ? "Câu lạc bộ" : "Cá nhân"} tone="info" /> },
              { header: "Quốc gia", sortValue: (row) => row.country?.name ?? "", width: "140px", className: "font-medium", cell: (row) => row.country?.name ?? "—" },
              { header: "Mã số thuế", sortValue: (row) => row.taxCode ?? "", width: "140px", className: "font-mono text-muted-foreground", cell: (row) => row.taxCode ?? "—" },
              {
                header: "Ngựa",
                sortValue: (row) => horsesOf(row.organizationName).length,
                width: "90px",
                className: "font-mono font-medium",
                cell: (row) => `${horsesOf(row.organizationName).length} con`,
              },
              {
                header: "Thao tác",
                width: "120px",
                cell: (row) => (
                  <button type="button" className="w-fit font-medium" onClick={() => setSelected(row)}>
                    Xem chi tiết →
                  </button>
                ),
              },
            ]}
          />
        )}
        {tab === "horses" && (
          <div className="flex flex-col gap-2.5 lg:min-h-0 lg:flex-1 lg:flex-row">
            <div className="flex min-w-0 flex-1 flex-col lg:min-h-0">
              <ListTable
                key="horses"
                rows={horseRows}
                rowKey={(row) => row.id}
                onRowClick={(row) => setPickedHorse(row.id)}
                selectedKey={horse?.id}
                minWidth={700}
                noun="ngựa"
                loading={horses.loading}
                error={horses.error}
                onRetry={horses.reload}
                emptyText="Không có ngựa nào phù hợp."
                columns={[
                  {
                    header: "Tên ngựa & Giống", sortValue: (row) => row.name,
                    width: "minmax(170px,1fr)",
                    cell: (row) => (
                      <span className="block">
                        <span className="block font-semibold">{row.name}</span>
                        <span className="text-muted-foreground">{row.breed ?? "—"}</span>
                      </span>
                    ),
                  },
                  { header: "Số Microchip (ISO)", sortValue: (row) => row.microchipNo, width: "150px", className: "font-mono font-medium", cell: (row) => row.microchipNo },
                  { header: "Chủ sở hữu / CLB", sortValue: (row) => row.ownerName, width: "160px", className: "font-medium", cell: (row) => row.ownerName },
                  { header: "Cân nặng", sortValue: (row) => row.weightKg ?? 0, width: "90px", className: "text-muted-foreground", cell: (row) => (row.weightKg ? `${row.weightKg} kg` : "—") },
                  { header: "Giới tính", sortValue: (row) => row.sex ?? "", width: "90px", cell: (row) => (row.sex ? HORSE_SEX_LABELS[row.sex] : "—") },
                ]}
              />
            </div>
            {horse && <HorsePanel horse={horse} orders={[]} />}
          </div>
        )}

        {creating && (
          <UserDialog
            onClose={() => setCreating(false)}
            onSaved={() => {
              setCreating(false);
              users.reload();
            }}
          />
        )}
        {pending && (
          <ConfirmDialog
            open
            onClose={() => setPending(null)}
            onConfirm={() => setStatus(pending.id, pending.status)}
            title={`${pending.status === "LOCKED" ? "Khóa" : "Vô hiệu hóa"} tài khoản ${pending.name}?`}
            description="Người này sẽ không đăng nhập được cho đến khi được kích hoạt lại."
            confirmLabel={pending.status === "LOCKED" ? "Khóa tài khoản" : "Vô hiệu hóa"}
            cancelLabel="Đóng"
            loading={busy}
          />
        )}
        {selected && <CustomerDrawer customer={selected} horses={horsesOf(selected.organizationName)} onClose={() => setSelected(null)} />}
      </div>
    </AuthGuard>
  );
}
