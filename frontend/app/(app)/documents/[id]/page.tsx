"use client";

import { useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { AuthGuard } from "@/components/auth/auth-guard";
import { Button } from "@/components/ui/button";
import { DocumentReviewDialog } from "@/components/ui/document-review-dialog";
import { DocumentSubmitDialog } from "@/components/ui/document-submit-dialog";
import { DocumentUploadDialog } from "@/components/ui/document-upload-dialog";
import { Fact } from "@/components/ui/fact";
import { FileLink } from "@/components/ui/file-link";
import { LoadState } from "@/components/ui/load-state";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import { useCountryFlag } from "@/hooks/use-country-flag";
import { floatFollow } from "@/hooks/use-float-follow";
import * as ui from "@/lib/figma-classes";
import { AGENCY_LABELS, APPROVAL_STATUS_META, documentName, formatDate, formatDateTime, ORDER_STATUS_META, REQUIREMENT_TYPE_LABELS } from "@/lib/format";
import { appliesTo } from "@/lib/regulation-rules";
import { cn } from "@/lib/utils";
import { managerService, orderService } from "@/services";
import { useAuthStore } from "@/stores";
import { toast } from "@/stores/toast-store";
import type { ApprovalStatus } from "@/types/domain";
import type { LegalDocument } from "@/types/manager";

// Giấy cần xử lý đứng trước.
const STATUS_RANK: Record<ApprovalStatus, number> = { REJECTED: 0, MISSING: 1, SUBMITTED: 2, UNDER_REVIEW: 3, APPROVED: 4 };

// Bước tiếp theo của Chuyên viên theo trạng thái giấy tờ.
const NEXT_ACTION: Partial<Record<ApprovalStatus, { kind: "upload" | "submit" | "review"; label: string }>> = {
  MISSING: { kind: "upload", label: "Tải giấy lên" },
  REJECTED: { kind: "upload", label: "Tải bản mới" },
  SUBMITTED: { kind: "submit", label: "Nộp cơ quan" },
  UNDER_REVIEW: { kind: "review", label: "Ghi kết quả" },
};

export default function DocumentChecklistPage() {
  const { id } = useParams<{ id: string }>();
  const { data, error, reload } = useAsync(async () => {
    const [docs, order] = await Promise.all([managerService.documents(id), orderService.get(id)]);
    const [horses, regulations] = await Promise.all([managerService.horses(), managerService.regulations(order.destination.countryId)]);
    return { docs, order, horses, regulations: regulations.filter((item) => appliesTo(item, order.destination.cityId)) };
  }, id);
  const [dialog, setDialog] = useState<{ kind: "upload" | "submit" | "review"; doc: LegalDocument; horseName: string } | null>(null);
  const [busy, setBusy] = useState(false);
  const user = useAuthStore((s) => s.user);
  const specialist = user?.role === "TRANSPORT_SPECIALIST";
  const flag = useCountryFlag();
  const loaded = data?.order.id === id ? data : undefined;

  if (!loaded) return <LoadState error={error} onRetry={reload} />;
  const { docs, order, horses, regulations } = loaded;
  // Máy chủ đòi giấy còn hạn tới ngày đến, chưa có ngày đến thì tính theo ngày đi.
  const arrivalDay = (order.requestedArrival ?? order.requestedDeparture).slice(0, 10);
  const canAct = specialist && order.specialist?.id === user.id && order.status === "DOC_PROCESSING";

  async function run(action: () => Promise<void>, message: string) {
    setBusy(true);
    try {
      await action();
      toast.success(message);
      setDialog(null);
      reload();
    } catch (cause) {
      toast.error("Không thực hiện được", cause instanceof Error ? cause.message : undefined);
    } finally {
      setBusy(false);
    }
  }

  const dialogProps = dialog ? { doc: dialog.doc, horseName: dialog.horseName, onClose: () => setDialog(null) } : null;
  const count = (status: ApprovalStatus) => docs.horses.flatMap((h) => h.documents).filter((d) => d.approvalStatus === status).length;
  const badge = <StatusBadge dot {...ORDER_STATUS_META[order.status]} />;

  return (
    <AuthGuard allowedRoles={["LOGISTICS_MANAGER", "TRANSPORT_SPECIALIST"]}>
      <div className={ui.PAGE}>
        <StaffHeader title={`Hồ sơ Kiểm dịch · ${order.orderCode}`} description={
            <>
              {order.customerName} · {flag(order.origin.countryId)}
              {order.origin.cityName} → {flag(order.destination.countryId)}
              {order.destination.cityName}
            </>
          }>
          <Link href="/documents" className={ui.HEADER_BUTTON}>
            ← Danh sách hồ sơ
          </Link>
          <Link href={`/orders/${order.id}`} className={ui.HEADER_BUTTON}>
            Xem đơn
          </Link>
        </StaffHeader>
        {error && (
          <p role="alert" className="text-sm text-destructive">
            {error}
          </p>
        )}

        <div className="grid items-start gap-[19px] xl:grid-cols-[minmax(0,1fr)_404px]">
          <div className="space-y-[15px]">
            <section className={cn(ui.CARD, "space-y-[15px]")}>
              <div className="flex flex-wrap items-center gap-2.5">
                <h2 className="text-[15px] font-semibold">Thông tin hồ sơ &amp; Tuyến vận chuyển</h2>
                {badge}
              </div>
              <div className="grid gap-x-[19px] gap-y-[15px] border-t border-border-subtle pt-[15px] sm:grid-cols-2">
                <Fact label="Khách hàng (CLB)" value={order.customerName} hint={`${order.horseCount} ngựa đua`} />
                <Fact
                  label="Tuyến vận chuyển"
                  value={
                    <>
                      {flag(order.origin.countryId)}
                      {order.origin.cityName} → {flag(order.destination.countryId)}
                      {order.destination.cityName}
                    </>
                  }
                  hint={`${order.origin.countryName} → ${order.destination.countryName}`}
                />
                <Fact label="Khởi hành dự kiến" value={formatDateTime(order.requestedDeparture)} />
                <Fact
                  label={`Quy định ${order.destination.countryName}`}
                  value={
                    regulations.length === 0
                      ? "Chưa có quy định"
                      : regulations.map((item) => (
                          <span key={item.id} className="block">
                            {flag(order.destination.countryId)}
                            {[REQUIREMENT_TYPE_LABELS[item.requirementType], item.checkpointName, item.quarantineDays && `cách ly ${item.quarantineDays} ngày`].filter(Boolean).join(" · ")}
                          </span>
                        ))
                  }
                />
              </div>
            </section>

            <section className={cn(ui.CARD, "space-y-[15px]")}>
              <h2 className="text-[15px] font-semibold">Giấy tờ theo ngựa ({docs.horses.length})</h2>
              {docs.horses.length === 0 && <p className="text-sm text-muted-foreground">Đơn này chưa có danh mục giấy tờ.</p>}
              {docs.horses.map((horse, index) => {
                const profile = horses.find((h) => h.id === horse.horseId);
                // Đơn luôn có mã chip; giống và cân nặng lấy từ hồ sơ ngựa nếu có.
                const microchip = order.horses.find((h) => h.horseId === horse.horseId)?.microchipNo ?? profile?.microchipNo;
                // Để đối chiếu với bản scan giấy tờ.
                const identity = [
                  profile?.passportNo && `Hộ chiếu ${profile.passportNo}`,
                  profile?.birthDate && `Sinh ${formatDate(profile.birthDate)}`,
                  profile?.color && `Màu lông ${profile.color.toLowerCase()}`,
                ]
                  .filter(Boolean)
                  .join(" · ");
                return (
                  <article key={horse.horseId} className="border-t border-border-subtle pt-[15px]">
                    <div className="flex flex-wrap justify-between gap-2 pb-1">
                      <h3 className="text-[13px] font-semibold">
                        {index + 1}. {[horse.horseName, profile?.breed, profile?.weightKg && `${profile.weightKg} kg`].filter(Boolean).join(" · ")}
                      </h3>
                      {microchip && <p className="font-mono text-xs text-muted-foreground">Mã chip: {microchip}</p>}
                    </div>
                    {identity && <p className="pb-1 text-xs text-muted-foreground">{identity}</p>}
                    <ul>
                      {[...horse.documents]
                        .sort((x, y) => STATUS_RANK[x.approvalStatus] - STATUS_RANK[y.approvalStatus])
                        .map((doc) => {
                          const next = canAct ? NEXT_ACTION[doc.approvalStatus] : undefined;
                          const expired = doc.expiryDate !== null && doc.expiryDate < arrivalDay;
                          return (
                            <li
                              key={doc.id}
                              className="grid items-center gap-2.5 border-t border-border-subtle py-2.5 text-xs first:border-0 sm:grid-cols-[minmax(0,1.2fr)_minmax(0,1fr)_130px_120px]"
                            >
                              <div>
                                <p className="font-semibold">{documentName(doc)}</p>
                                <p className="font-mono text-muted-foreground">{doc.docNumber ?? "Chưa có số"}</p>
                                {doc.expiryDate && (
                                  <p className={cn("font-mono text-muted-foreground", expired && "font-medium text-destructive")}>
                                    {expired ? `Hết hạn ${formatDate(doc.expiryDate)}, trước ngày đến` : `${formatDate(doc.issueDate)} → ${formatDate(doc.expiryDate)}`}
                                  </p>
                                )}
                                {doc.fileUrl && (
                                  <FileLink url={doc.fileUrl} className="font-medium text-[var(--status-info-fg)] underline">
                                    Mở tệp
                                  </FileLink>
                                )}
                              </div>
                              <div>
                                <p>{doc.agency ? AGENCY_LABELS[doc.agency] : "Chưa nộp cơ quan"}</p>
                                {doc.agencyRefNo && <p className="font-mono text-muted-foreground">{doc.agencyRefNo}</p>}
                                {doc.uploadedByName && <p className="text-muted-foreground">Tải lên: {[doc.uploadedByName, doc.submittedAt && formatDateTime(doc.submittedAt)].filter(Boolean).join(" · ")}</p>}
                                {doc.verifiedByName && <p className="text-muted-foreground">Duyệt: {[doc.verifiedByName, doc.approvedAt && formatDateTime(doc.approvedAt)].filter(Boolean).join(" · ")}</p>}
                                {doc.rejectReason && <p className="text-destructive">{doc.rejectReason}</p>}
                              </div>
                              <div>
                                <StatusBadge dot label={APPROVAL_STATUS_META[doc.approvalStatus].label} tone={APPROVAL_STATUS_META[doc.approvalStatus].tone} className="whitespace-nowrap" />
                              </div>
                              <div className="flex gap-1.5 sm:justify-end">
                                {next && (
                                  <button type="button" className={ui.ROW_BUTTON_PRIMARY} onClick={() => setDialog({ kind: next.kind, doc, horseName: horse.horseName })}>
                                    {next.label}
                                  </button>
                                )}
                              </div>
                            </li>
                          );
                        })}
                    </ul>
                  </article>
                );
              })}
            </section>
          </div>

          {/* Trôi theo khi cuộn, giống thẻ phê duyệt ở chi tiết đơn. */}
          <div ref={floatFollow} className="transition-transform duration-700 ease-[cubic-bezier(0.22,1,0.36,1)]">
            <section className="space-y-[15px] rounded-[15px] border bg-card p-[19px] shadow-[0_18px_40px_-18px_rgba(16,24,40,0.35)]">
              <div className="flex items-center justify-between gap-2">
                <h2 className="font-mono text-sm font-medium">Tiến độ thẩm định</h2>
                {badge}
              </div>
              <div className="space-y-1.5">
                <p className="text-2xl font-semibold tabular-nums">
                  {docs.approvedCount}/{docs.totalCount} đạt
                </p>
                <span aria-hidden="true" className="block h-1.5 overflow-hidden rounded-full bg-muted">
                  <span className="block h-full bg-[var(--status-success-fg)]" style={{ width: `${docs.totalCount ? (docs.approvedCount / docs.totalCount) * 100 : 0}%` }} />
                </span>
              </div>
              <dl className="text-xs">
                {[
                  ["Cần bổ sung", count("REJECTED")],
                  ["Còn thiếu", count("MISSING")],
                  ["Chờ nộp cơ quan", count("SUBMITTED")],
                  ["Đang thẩm định", count("UNDER_REVIEW")],
                ].map(([label, value]) => (
                  <div key={label} className="flex justify-between border-t border-border-subtle py-2">
                    <dt className="text-muted-foreground">{label}</dt>
                    <dd className="font-semibold tabular-nums">{value}</dd>
                  </div>
                ))}
              </dl>
              <Fact label="Chuyên viên phụ trách" value={order.specialist?.fullName ?? "Chưa phân công"} hint={order.specialist?.email} />
              {canAct && (
                <Button
                  className="w-full"
                  disabled={busy || docs.missingCount + docs.rejectedCount === 0}
                  onClick={() => run(() => managerService.remindDocuments(order.id), "Đã nhắc khách bổ sung giấy tờ")}
                >
                  Nhắc bổ sung
                </Button>
              )}
            </section>
          </div>
        </div>

        {dialogProps && dialog?.kind === "upload" && <DocumentUploadDialog {...dialogProps} minExpiry={arrivalDay} busy={busy} onSubmit={run} />}
        {dialogProps && dialog?.kind === "submit" && <DocumentSubmitDialog {...dialogProps} busy={busy} onSubmit={run} />}
        {dialogProps && dialog?.kind === "review" && <DocumentReviewDialog {...dialogProps} busy={busy} onSubmit={run} />}
      </div>
    </AuthGuard>
  );
}
