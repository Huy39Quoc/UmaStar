"use client";

import { useState, type FormEvent } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { ApiError } from "@/api/client";
import { AuthGuard } from "@/components/auth/auth-guard";
import { LoadState } from "@/components/ui/load-state";
import { PillTabs } from "@/components/ui/pill-tabs";
import { StaffHeader } from "@/components/ui/staff-header";
import { StatusBadge } from "@/components/ui/status-badge";
import { StoredPhoto } from "@/components/ui/stored-photo";
import { useAsync } from "@/hooks";
import * as ui from "@/lib/figma-classes";
import { formatCurrency, formatDateTime } from "@/lib/format";
import { cn } from "@/lib/utils";
import { managerService, orderService } from "@/services";
import { toast } from "@/stores/toast-store";

const BOX = "space-y-1.5 rounded-[10px] border border-[var(--glass-border)] bg-uma-white/50 p-3 text-xs";

export default function HandoverPage() {
  const { id } = useParams<{ id: string }>();
  const { data, error, reload } = useAsync(async () => {
    const [order, trips, changes] = await Promise.all([
      orderService.get(id),
      managerService.tracking(id),
      managerService.routeChanges(),
    ]);
    const delivered = ["DELIVERED", "COMPLETED"].includes(order.status);
    // Mỗi chuyến đã giao có một biên bản riêng; 404 nghĩa là chưa lập.
    const handovers = (
      await Promise.all(
        trips
          .filter((trip) => trip.status === "DELIVERED")
          .map(async (trip) => {
            const record = await managerService.handover(trip.tripId).catch((cause) => {
              if (cause instanceof ApiError && cause.status === 404) return null;
              throw cause;
            });
            return record ? [{ ...record, sequenceNo: trip.sequenceNo }] : [];
          }),
      )
    ).flat();
    const extra = changes
      .filter((c) => c.orderId === id && c.status === "APPROVED")
      .reduce((sum, c) => sum + (c.extraCost ?? 0), 0);
    return { order, handovers, extra, delivered };
  }, id);
  const [leg, setLeg] = useState("");
  const [cost, setCost] = useState("");
  const [busy, setBusy] = useState(false);
  const loaded = data?.order.id === id ? data : undefined;

  if (!loaded) return <LoadState error={error} onRetry={reload} />;
  const { order, handovers, extra, delivered } = loaded;
  // Mở sẵn biên bản của chuyến giao sau cùng.
  const handover = handovers.find((item) => String(item.sequenceNo) === leg) ?? handovers[handovers.length - 1];
  const currency = order.currency ?? "USD";

  async function saveCost(event: FormEvent) {
    event.preventDefault();
    const value = Number(cost.replaceAll(",", ""));
    if (cost.trim() === "" || !(value >= 0)) return void toast.warning("Nhập chi phí thực tế hợp lệ");
    setBusy(true);
    try {
      await managerService.setFinalCost(id, value);
      toast.success("Đã cập nhật chi phí thực tế");
    } catch (cause) {
      toast.error("Không lưu được", cause instanceof Error ? cause.message : undefined);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthGuard allowedRoles={["LOGISTICS_MANAGER"]}>
      <div className={ui.PAGE}>
        <StaffHeader
          title="Biên bản bàn giao & Chốt chi phí"
          description="Đối chiếu chứng từ bàn giao tại đích, phản hồi khách hàng và chốt chi phí thực tế."
        >
          <Link href="/orders" className={ui.HEADER_BUTTON}>
            ← Đơn vận chuyển
          </Link>
          <button type="button" className={ui.HEADER_BUTTON} onClick={() => window.print()}>
            In biên bản PDF
          </button>
        </StaffHeader>

        <div className="grid items-start gap-[18px] xl:grid-cols-[minmax(0,1fr)_376px]">
          <section className={cn(ui.CARD, "space-y-3")}>
            <div className="flex flex-wrap items-end justify-between gap-2">
              <div>
                <p className="text-xs text-muted-foreground">Biên bản bàn giao ngựa đua · {delivered ? "Đã giao" : "Chưa giao"}</p>
                <h2 className="text-[15px] font-semibold">
                  Đơn {order.orderCode} · {order.origin.cityName} → {order.destination.cityName}
                </h2>
              </div>
              {handover && <p className="font-mono text-xs text-muted-foreground">{formatDateTime(handover.handedOverAt)}</p>}
            </div>
            {handover && handovers.length > 1 && (
              <PillTabs
                value={String(handover.sequenceNo)}
                onChange={setLeg}
                options={handovers.map((item) => ({ value: String(item.sequenceNo), label: `Chặng ${item.sequenceNo}` }))}
              />
            )}
            {!handover && <p className="text-sm text-muted-foreground">Chưa có biên bản bàn giao cho đơn này.</p>}
            {handover && (
              <>
                <div className="grid gap-3 sm:grid-cols-2">
                  <div className={BOX}>
                    <h3 className="font-semibold">Người nhận &amp; Địa điểm bàn giao</h3>
                    <p>
                      {order.customerName} ({handover.receiverName})
                    </p>
                    <p>SĐT: {handover.receiverPhone ?? "—"}</p>
                    <p>{handover.handoverLocation}</p>
                  </div>
                  <div className={BOX}>
                    <h3 className="font-semibold">Tình trạng sức khỏe khi giao</h3>
                    <p>{handover.horseConditionOnArrival ?? "Không ghi nhận"}</p>
                    <p>Người bàn giao ký xác nhận: {handover.handedOverByName}</p>
                  </div>
                </div>
                <h3 className="text-[13px] font-semibold">Ảnh minh chứng bàn giao &amp; Chữ ký điện tử</h3>
                <div className="grid gap-3 sm:grid-cols-2">
                  {[
                    ["Ảnh minh chứng bàn giao", handover.photoUrl, handover.handoverLocation],
                    ["Chữ ký điện tử người nhận", handover.signatureUrl, `Người nhận: ${handover.receiverName}`],
                  ].map(([title, url, caption]) => (
                    <figure key={title} className={BOX}>
                      <p className="font-semibold">{title}</p>
                      {url ? (
                        <StoredPhoto url={url} label={title ?? ""} className="block h-[104px] rounded-lg bg-uma-white bg-contain bg-center bg-no-repeat" />
                      ) : (
                        <p className="flex h-[104px] items-center justify-center rounded-lg bg-uma-white text-muted-foreground">Chưa có tệp</p>
                      )}
                      <figcaption className="text-muted-foreground">{caption}</figcaption>
                    </figure>
                  ))}
                </div>
              </>
            )}
          </section>

          <div className="space-y-[15px]">
            {handover && (
              <section className={cn(ui.CARD, "space-y-2 text-xs")}>
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <h2 className="text-[13px] font-semibold">Xác nhận từ khách hàng</h2>
                  <StatusBadge
                    dot
                    label={handover.confirmedByCustomer ? `Đã xác nhận${handover.rating ? ` · ${handover.rating}/5 ★` : ""}` : "Chờ xác nhận"}
                    tone={handover.confirmedByCustomer ? "success" : "warning"}
                  />
                </div>
                {handover.confirmedAt && <p className="font-mono text-muted-foreground">{formatDateTime(handover.confirmedAt)}</p>}
                {handover.feedback && <p>“{handover.feedback}”</p>}
              </section>
            )}
            <form onSubmit={saveCost} className={cn(ui.CARD, "space-y-2.5 text-xs")}>
              <h2 className="text-[13px] font-semibold">Chốt chi phí thực tế (Manager)</h2>
              <dl className="space-y-1.5">
                <div className="flex justify-between">
                  <dt className="text-muted-foreground">Báo giá ban đầu</dt>
                  <dd className="font-mono">{formatCurrency(order.quotedPrice, currency)}</dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-muted-foreground">Chi phí phát sinh được duyệt</dt>
                  <dd className="font-mono">+{formatCurrency(extra, currency)}</dd>
                </div>
                {cost !== "" && order.quotedPrice != null && (
                  <div className="flex justify-between">
                    <dt className="text-muted-foreground">Chênh lệch so với báo giá</dt>
                    <dd className="font-mono">{formatCurrency(Number(cost.replaceAll(",", "")) - order.quotedPrice, currency)}</dd>
                  </div>
                )}
              </dl>
              <label className={ui.LABEL}>
                Tổng chi phí thực tế ({currency}) *
                <input inputMode="decimal" className={ui.FIELD} value={cost} disabled={!delivered} onChange={(e) => setCost(e.target.value)} />
              </label>
              <button type="submit" disabled={busy || !delivered} className={ui.ROW_BUTTON_PRIMARY}>
                Cập nhật chi phí thực tế
              </button>
            </form>
          </div>
        </div>
      </div>
    </AuthGuard>
  );
}
