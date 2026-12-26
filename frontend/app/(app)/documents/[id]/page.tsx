"use client";

import { useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { AuthGuard } from "@/components/auth/auth-guard";
import { Fact } from "@/components/ui/fact";
import { ListTable } from "@/components/ui/list-table";
import { LoadState } from "@/components/ui/load-state";
import { PillTabs } from "@/components/ui/pill-tabs";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { AGENCY_LABELS, APPROVAL_STATUS_META, DOC_TYPE_LABELS, formatDate, formatDateTime, ORDER_STATUS_META } from "@/lib/format";
import { cn } from "@/lib/utils";
import { managerService, orderService } from "@/services";
import type { ApprovalStatus } from "@/types/domain";

// Giấy cần xử lý đứng trước.
const STATUS_RANK: Record<ApprovalStatus, number> = { REJECTED: 0, MISSING: 1, SUBMITTED: 2, UNDER_REVIEW: 3, APPROVED: 4 };

export default function DocumentChecklistPage() {
  const { id } = useParams<{ id: string }>();
  const { data, error, loading, reload } = useAsync(async () => {
    const [docs, order] = await Promise.all([managerService.documents(id), orderService.get(id)]);
    const [horses, regulations] = await Promise.all([managerService.horses(), managerService.regulations(order.destination.countryId)]);
    return { docs, order, horses, regulation: regulations.find((r) => r.requirementType === "QUARANTINE") };
  }, id);
  const [picked, setPicked] = useState("");
  const loaded = data?.order.id === id ? data : undefined;

  if (!loaded) return <LoadState error={error} onRetry={reload} />;
  const { docs, order, horses, regulation } = loaded;
  const horse = docs.horses.find((h) => h.horseId === picked) ?? docs.horses[0];
  const profile = horses.find((h) => h.id === horse?.horseId);
  // Đơn luôn có số vi mạch; giống và cân nặng lấy từ hồ sơ ngựa nếu có.
  const microchip = order.horses.find((h) => h.horseId === horse?.horseId)?.microchipNo ?? profile?.microchipNo;
  const horseInfo = [profile?.breed, profile?.weightKg && `${profile.weightKg} kg`, microchip && `Vi mạch ${microchip}`].filter(Boolean).join(" · ");
  const rows = [...(horse?.documents ?? [])].sort((a, b) => STATUS_RANK[a.approvalStatus] - STATUS_RANK[b.approvalStatus]);
  const departureDay = order.requestedDeparture.slice(0, 10);

  return (
    <AuthGuard allowedRoles={["LOGISTICS_MANAGER"]}>
      <div className={ui.LIST_PAGE}>
        <StaffHeader title={`Hồ sơ Kiểm dịch · ${order.orderCode}`} description={`${order.customerName} · ${order.origin.cityName} → ${order.destination.cityName}`}>
          <Link href="/documents" className={ui.HEADER_BUTTON}>
            ← Danh sách hồ sơ
          </Link>
          <Link href={`/orders/${order.id}`} className={ui.HEADER_BUTTON}>
            Xem đơn
          </Link>
        </StaffHeader>

        <section className={cn(ui.CARD, "grid gap-4 sm:grid-cols-2 lg:grid-cols-4")}>
          <div className="space-y-1.5">
            <Fact label="Giấy đã đạt" value={`${docs.approvedCount}/${docs.totalCount}`} hint={`${docs.rejectedCount} từ chối · ${docs.missingCount} thiếu`} />
            <StatusBadge dot {...ORDER_STATUS_META[order.status]} />
          </div>
          <Fact label="Khởi hành dự kiến" value={formatDateTime(order.requestedDeparture)} />
          <Fact label="Chuyên viên phụ trách" value={order.specialist?.fullName ?? "Chưa phân công"} hint={order.specialist?.email} />
          <Fact
            label={`Quy định ${order.destination.countryName}`}
            value={regulation?.checkpointName ?? "Chưa có quy định"}
            hint={regulation?.quarantineDays ? `Cách ly ${regulation.quarantineDays} ngày` : null}
          />
        </section>

        {horse ? (
          <>
            <div className="flex flex-wrap items-center justify-between gap-3">
              {docs.horses.length > 1 ? (
                <div className="flex flex-wrap items-center gap-3">
                  <h2 className="text-[13px] font-semibold">Ngựa trong đơn</h2>
                  <PillTabs
                    value={horse.horseId}
                    onChange={setPicked}
                    options={docs.horses.map((h) => ({
                      value: h.horseId,
                      label: h.horseName,
                      // Số trên tab là số giấy chưa đạt của ngựa đó.
                      count: h.documents.filter((d) => d.approvalStatus !== "APPROVED").length || undefined,
                    }))}
                  />
                </div>
              ) : (
                <h2 className="text-[13px] font-semibold">Giấy tờ của {horse.horseName}</h2>
              )}
              <p className="text-xs text-muted-foreground">{horseInfo}</p>
            </div>
            <ListTable
              key={horse.horseId}
              rows={rows}
              rowKey={(doc) => doc.id}
              minWidth={960}
              noun="giấy tờ"
              loading={loading}
              error={error}
              onRetry={reload}
              emptyText="Ngựa này chưa có giấy tờ nào."
              columns={[
                { header: "Loại giấy tờ", sortValue: (d) => DOC_TYPE_LABELS[d.docType], width: "minmax(180px,1fr)", className: "font-semibold", cell: (d) => DOC_TYPE_LABELS[d.docType] },
                {
                  header: "Số & hiệu lực",
                  width: "200px",
                  className: "font-mono",
                  cell: (d) => (
                    <span className="block">
                      <span className="block">{d.docNumber ?? "—"}</span>
                      {d.expiryDate && (
                        <span className={cn("block text-muted-foreground", d.expiryDate < departureDay && "font-medium text-destructive")}>
                          {d.expiryDate < departureDay ? `Hết hạn ${formatDate(d.expiryDate)}, trước ngày đi` : `${formatDate(d.issueDate)} → ${formatDate(d.expiryDate)}`}
                        </span>
                      )}
                    </span>
                  ),
                },
                {
                  header: "Cơ quan thẩm định",
                  width: "170px",
                  cell: (d) => (
                    <span className="block">
                      <span className="block">{d.agency ? AGENCY_LABELS[d.agency] : "Chưa nộp"}</span>
                      {d.agencyRefNo && <span className="block font-mono text-muted-foreground">{d.agencyRefNo}</span>}
                    </span>
                  ),
                },
                {
                  header: "Tệp",
                  width: "92px",
                  cell: (d) =>
                    d.fileUrl ? (
                      <a href={d.fileUrl} target="_blank" rel="noreferrer" className="font-medium text-[var(--status-info-fg)] underline">
                        Xem tệp
                      </a>
                    ) : (
                      <span className="text-muted-foreground">Chưa tải</span>
                    ),
                },
                {
                  header: "Người thực hiện",
                  width: "160px",
                  className: "text-muted-foreground",
                  cell: (d) => (
                    <span className="block">
                      {d.uploadedByName && <span className="block">Tải lên: {d.uploadedByName}</span>}
                      {d.verifiedByName && <span className="block">Duyệt: {d.verifiedByName}</span>}
                      {!d.uploadedByName && !d.verifiedByName && "—"}
                    </span>
                  ),
                },
                {
                  header: "Trạng thái",
                  sortValue: (d) => STATUS_RANK[d.approvalStatus],
                  width: "180px",
                  cell: (d) => (
                    <span className="block space-y-1">
                      <StatusBadge dot label={APPROVAL_STATUS_META[d.approvalStatus].label} tone={APPROVAL_STATUS_META[d.approvalStatus].tone} className="whitespace-nowrap" />
                      {d.rejectReason && <span className="block text-destructive">{d.rejectReason}</span>}
                    </span>
                  ),
                },
              ]}
            />
          </>
        ) : (
          <p className="text-sm text-muted-foreground">Đơn này chưa có danh mục giấy tờ.</p>
        )}
      </div>
    </AuthGuard>
  );
}
