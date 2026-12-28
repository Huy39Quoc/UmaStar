"use client";

import { useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { AuthGuard } from "@/components/auth/auth-guard";
import { Button } from "@/components/ui/button";
import { Fact } from "@/components/ui/fact";
import { Input } from "@/components/ui/input";
import { LoadState } from "@/components/ui/load-state";
import { Modal } from "@/components/ui/modal";
import { PhotoStrip } from "@/components/ui/photo-strip";
import { ReasonDialog } from "@/components/ui/reason-dialog";
import { Select } from "@/components/ui/select";
import { SpecialistOrder } from "@/components/ui/specialist-order";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAsync } from "@/hooks";
import { floatFollow } from "@/hooks/use-float-follow";
import { formatDateTime, ORDER_STATUS_META } from "@/lib/format";
import { managerService, orderService } from "@/services";
import { useAuthStore } from "@/stores";
import { toast } from "@/stores/toast-store";
import type { OrderDetail, OrderPlace, OrderStatus } from "@/types/domain";

// Cùng quy tắc với backend: Manager hủy được tới khi đơn khởi hành, đổi người phụ trách được tới khi đơn kết thúc.
const CANCELLABLE: OrderStatus[] = ["PENDING", "APPROVED", "DOC_PROCESSING", "READY"];
const REASSIGNABLE: OrderStatus[] = ["APPROVED", "DOC_PROCESSING", "READY", "IN_TRANSIT", "DELIVERED"];
const CARD = "rounded-[15px] border bg-card px-5 py-[19px]";
const HEADER_LINK =
  "inline-flex h-[38px] items-center rounded-[10px] border border-input bg-uma-white/80 px-4 text-[13px] font-medium";
const DAY = 86_400_000;

const placeName = (place: OrderPlace) => `${place.cityName} · ${place.countryName}`;

export default function OrderDetailPage() {
  const { id } = useParams<{ id: string }>();
  const order = useAsync(() => orderService.get(id), id);
  const specialist = useAuthStore((s) => s.user?.role === "TRANSPORT_SPECIALIST");
  // Chuyên viên không có quyền gọi danh sách nhân sự và khách hàng.
  const extra = useAsync(
    async () =>
      specialist ? undefined : Promise.all([
        orderService.staff("TRANSPORT_SPECIALIST"),
        orderService.staff("FLEET_COORDINATOR"),
        managerService.customers(),
        managerService.horses(),
      ]),
    `order-extra:${specialist}`,
  );
  const [price, setPrice] = useState("");
  const [currency, setCurrency] = useState("USD");
  const [specialistId, setSpecialistId] = useState("");
  const [coordinatorId, setCoordinatorId] = useState("");
  const [closing, setClosing] = useState<"reject" | "cancel" | null>(null);
  const [busy, setBusy] = useState(false);
  const [reassign, setReassign] = useState(false);

  const data = order.data?.id === id ? order.data : undefined;
  const [specialists = [], coordinators = [], customers = [], horses = []] = extra.data ?? [];

  async function run(action: () => Promise<OrderDetail>, message: string) {
    setBusy(true);
    try {
      await action();
      toast.success(message);
      setClosing(null);
      order.reload();
    } catch (error) {
      toast.error("Không thực hiện được", error instanceof Error ? error.message : undefined);
    } finally {
      setBusy(false);
    }
  }

  function approve() {
    const quotedPrice = Number(price.replaceAll(",", ""));
    if (!(quotedPrice > 0) || !specialistId || !coordinatorId) {
      return void toast.warning("Nhập báo giá lớn hơn 0 và chọn đủ hai người phụ trách");
    }
    void run(
      () => orderService.approve(id, { quotedPrice, currency, specialistId, coordinatorId }),
      "Đã duyệt và phân công đơn",
    );
  }

  function confirmClose(text: string) {
    void run(
      () => (closing === "reject" ? orderService.reject(id, text) : orderService.cancel(id, text)),
      closing === "reject" ? "Đã từ chối đơn" : "Đã hủy đơn",
    );
  }

  const toOptions = (users: typeof specialists, placeholder: string) => [
    { value: "", label: placeholder },
    ...users.map((user) => ({ value: user.id, label: `${user.fullName} (${user.email})` })),
  ];

  if (!data) {
    return <LoadState error={order.error} onRetry={order.reload} />;
  }

  if (specialist) {
    return (
      <AuthGuard allowedRoles={["TRANSPORT_SPECIALIST"]}>
        <SpecialistOrder order={data} />
      </AuthGuard>
    );
  }

  const pending = data.status === "PENDING";
  const customer = customers.find((item) => item.id === data.customerId);
  const badge = <StatusBadge dot {...ORDER_STATUS_META[data.status]} />;
  const leadDays = Math.ceil((Date.parse(data.requestedDeparture) - Date.parse(data.createdAt)) / DAY);
  const tripDays = data.requestedArrival
    ? Math.round((Date.parse(data.requestedArrival) - Date.parse(data.requestedDeparture)) / DAY)
    : null;

  return (
    <AuthGuard allowedRoles={["LOGISTICS_MANAGER"]}>
      <div className="space-y-[19px] lg:-mr-3 lg:-mt-2.5 lg:pl-3.5">
        <header className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-semibold">Chi tiết đơn {data.orderCode}</h1>
            <p className="mt-1 text-[13px] text-muted-foreground">
              {pending
                ? "Đối chiếu thông tin khách, ảnh ngựa trước chuyến và báo giá, phân công hoặc từ chối đơn."
                : "Đơn đã được xử lý và giao cho chuyên viên thủ tục cùng điều phối viên."}
            </p>
          </div>
          <div className="flex gap-2.5">
            <Link href="/orders" className={HEADER_LINK}>
              ← Danh sách đơn
            </Link>
            <Link href={`/documents/${id}`} className={HEADER_LINK}>
              Xem hồ sơ kiểm dịch →
            </Link>
            {REASSIGNABLE.includes(data.status) && (
              <button type="button" className="px-1 text-[13px] font-medium" onClick={() => setReassign(true)}>
                Đổi người phụ trách
              </button>
            )}
          </div>
        </header>

        <div className="grid items-start gap-[19px] xl:grid-cols-[minmax(0,1fr)_404px]">
          <div className="space-y-[15px]">
            <section className={`${CARD} space-y-[15px]`}>
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex flex-wrap items-center gap-2.5">
                  <h2 className="text-[15px] font-semibold">Thông tin đơn &amp; Tuyến vận chuyển</h2>
                  {badge}
                </div>
                <p className="font-mono text-xs text-muted-foreground">
                  Khách gửi: {formatDateTime(data.createdAt)}
                </p>
              </div>
              <div className="grid gap-x-[19px] gap-y-[15px] border-t border-border-subtle pt-[15px] sm:grid-cols-2">
                <Fact
                  label="Khách hàng (CLB)"
                  value={data.customerName}
                  hint={[customer?.email, customer?.phone].filter(Boolean).join(" · ")}
                />
                <Fact
                  label="Loại hình & Số lượng"
                  value={data.transportType === "DOMESTIC" ? "Nội địa" : "Quốc tế"}
                  hint={`${data.horseCount} ngựa đua · Mã đơn ${data.orderCode}`}
                />
                <Fact label="Điểm đi (Xuất phát)" value={placeName(data.origin)} hint={data.origin.address} />
                <Fact label="Điểm đến (Nhập cảnh)" value={placeName(data.destination)} hint={data.destination.address} />
                <Fact
                  label="Khởi hành dự kiến"
                  value={formatDateTime(data.requestedDeparture).replace(" ", " · ")}
                  hint={`Đặt trước ${leadDays} ngày`}
                />
                <Fact
                  label="Dự kiến đến đích"
                  value={formatDateTime(data.requestedArrival).replace(" ", " · ")}
                  hint={tripDays === null ? null : `Thời gian vận chuyển dự kiến: ${tripDays} ngày`}
                />
              </div>
              <div className="rounded-[9px] border border-[var(--glass-border)] bg-uma-white/50 px-3 py-[11px] text-xs">
                <p className="font-semibold text-muted-foreground">Yêu cầu đặc biệt từ khách hàng</p>
                <p className="mt-1 leading-[18px]">{data.specialRequirements ?? "Không có"}</p>
              </div>
            </section>

            <section className={`${CARD} space-y-[15px]`}>
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h2 className="text-[15px] font-semibold">
                  Danh sách Ngựa đua &amp; Ảnh trước chuyến ({data.horses.length})
                </h2>
                <Link href={`/documents/${id}`} className="text-xs font-medium text-[var(--status-info-fg)]">
                  Xem tiến độ hồ sơ kiểm dịch →
                </Link>
              </div>
              {data.horses.map((horse, index) => {
                const profile = horses.find((item) => item.id === horse.horseId);
                const title = [
                  horse.horseName,
                  profile?.breed,
                  profile?.weightKg && `${profile.weightKg} kg`,
                ].filter(Boolean);
                return (
                  <article key={horse.horseId} className="space-y-2.5 border-t border-border-subtle pt-[15px]">
                    <div className="flex flex-wrap justify-between gap-2">
                      <h3 className="text-[13px] font-semibold">
                        {index + 1}. {title.join(" · ")}
                      </h3>
                      <p className="font-mono text-xs text-muted-foreground">
                        {[horse.stallNumber && `Chuồng ${horse.stallNumber}`, `Mã chip: ${horse.microchipNo}`].filter(Boolean).join(" · ")}
                      </p>
                    </div>
                    {horse.specialNote && <p className="text-xs leading-[17px]">Ghi chú chăm sóc: {horse.specialNote}</p>}
                    {horse.preTransportNote && (
                      <p className="text-xs leading-[17px] text-muted-foreground">
                        Ghi chú trước chuyến: {horse.preTransportNote}
                      </p>
                    )}
                    <PhotoStrip urls={horse.preTransportPhotoUrls} />
                  </article>
                );
              })}
            </section>
          </div>

          {/* Trôi theo khi cuộn. Cửa sổ thấp thì thẻ tự cuộn bên trong. */}
          <div
            ref={floatFollow}
            className="space-y-[15px] transition-transform duration-700 ease-[cubic-bezier(0.22,1,0.36,1)] xl:max-h-[calc(100dvh-122px)] xl:overflow-y-auto xl:[scrollbar-width:thin]"
          >
            <section className="space-y-[15px] rounded-[15px] border bg-card p-[19px] shadow-[0_18px_40px_-18px_rgba(16,24,40,0.35)]">
              <div className="flex items-center justify-between gap-2">
                <h2 className="font-mono text-sm font-medium">
                  {pending ? "Phê duyệt, Báo giá & Phân công" : "Kết quả phê duyệt"}
                </h2>
                {badge}
              </div>
              {extra.error && <p className="text-sm text-destructive">{extra.error}</p>}
              {pending && (
                <div className="grid grid-cols-[minmax(0,1fr)_100px] gap-[11px]">
                  <Input
                    label="Báo giá dịch vụ *"
                    inputMode="decimal"
                    placeholder="22,400.00"
                    value={price}
                    onChange={(event) => setPrice(event.target.value)}
                  />
                  <Select
                    label="Tiền tệ *"
                    value={currency}
                    onChange={(event) => setCurrency(event.target.value)}
                    options={[
                      { value: "USD", label: "USD" },
                      { value: "VND", label: "VND" },
                    ]}
                  />
                </div>
              )}
              {!pending && (
                <>
                  <div className="grid grid-cols-[minmax(0,1fr)_100px] gap-[11px]">
                    <Input label="Báo giá đã duyệt" readOnly value={data.quotedPrice?.toLocaleString("en-US", { minimumFractionDigits: 2 }) ?? "—"} />
                    <Input label="Tiền tệ" readOnly value={data.currency ?? "—"} />
                  </div>
                  <Input label="Chuyên viên phụ trách" readOnly value={data.specialist ? `${data.specialist.fullName} (${data.specialist.email})` : "Chưa phân công"} />
                  <Input label="Điều phối viên phụ trách" readOnly value={data.coordinator ? `${data.coordinator.fullName} (${data.coordinator.email})` : "Chưa phân công"} />
                  <div className="grid grid-cols-2 gap-[11px]">
                    <Input label="Thời điểm phê duyệt" readOnly value={formatDateTime(data.approvedAt)} />
                    <Input label="Thời điểm phân công" readOnly value={formatDateTime(data.assignedAt)} />
                  </div>
                  {(data.rejectReason ?? data.cancelReason) && <p className="text-sm text-destructive">{data.rejectReason ?? data.cancelReason}</p>}
                  {data.status !== "REJECTED" && data.status !== "CANCELLED" && (
                    <div className="flex gap-2.5">
                      <Link href={`/orders/${id}/journey`} className={`${HEADER_LINK} flex-1 justify-center`}>
                        Theo dõi hành trình
                      </Link>
                      <Link href={`/orders/${id}/handover`} className={`${HEADER_LINK} flex-1 justify-center`}>
                        Biên bản bàn giao
                      </Link>
                    </div>
                  )}
                </>
              )}
              {CANCELLABLE.includes(data.status) && (
                <>
                  {pending && (
                  <>
                  <Select
                    label="Phân công Chuyên viên Thủ tục *"
                    value={specialistId}
                    onChange={(event) => setSpecialistId(event.target.value)}
                    options={toOptions(specialists, data.specialist?.fullName ?? "Chọn chuyên viên")}
                  />
                  <Select
                    label="Phân công Điều phối viên *"
                    value={coordinatorId}
                    onChange={(event) => setCoordinatorId(event.target.value)}
                    options={toOptions(coordinators, data.coordinator?.fullName ?? "Chọn điều phối viên")}
                  />
                  </>
                  )}
                  {pending && (
                    <div className="flex gap-2.5">
                      <Button className="flex-1" loading={busy} onClick={approve}>
                        Duyệt &amp; Phân công
                      </Button>
                      <Button
                        variant="destructive"
                        disabled={busy}
                        onClick={() => setClosing("reject")}
                      >
                        Từ chối đơn
                      </Button>
                    </div>
                  )}
                  <Button
                    variant="outline"
                    className="w-full border-input bg-uma-white/80"
                    disabled={busy}
                    onClick={() => setClosing("cancel")}
                  >
                    Hủy đơn (Manager)
                  </Button>
                </>
              )}
            </section>
          </div>
        </div>

        {closing && (
          <ReasonDialog
            title={`${closing === "reject" ? "Từ chối" : "Hủy"} đơn ${data.orderCode}`}
            label="Lý do"
            confirmLabel={closing === "reject" ? "Xác nhận từ chối" : "Xác nhận hủy đơn"}
            destructive
            busy={busy}
            onClose={() => setClosing(null)}
            onConfirm={confirmClose}
          />
        )}

        <Modal open={reassign} onClose={() => setReassign(false)} title="Đổi người phụ trách" description={`Đơn ${data.orderCode}. Người mới sẽ nhận thông báo.`}>
          <div className="space-y-3">
            <Select
              label="Chuyên viên thủ tục *"
              value={specialistId}
              onChange={(event) => setSpecialistId(event.target.value)}
              options={toOptions(specialists, data.specialist?.fullName ?? "Chọn chuyên viên")}
            />
            <Select
              label="Điều phối viên *"
              value={coordinatorId}
              onChange={(event) => setCoordinatorId(event.target.value)}
              options={toOptions(coordinators, data.coordinator?.fullName ?? "Chọn điều phối viên")}
            />
            <div className="flex gap-2.5">
              <Button
                loading={busy}
                disabled={!specialistId && !coordinatorId}
                onClick={() => {
                  setReassign(false);
                  void run(
                    () => orderService.assign(id, { specialistId: specialistId || undefined, coordinatorId: coordinatorId || undefined }),
                    "Đã đổi người phụ trách",
                  );
                }}
              >
                Lưu phân công
              </Button>
              <Button variant="outline" onClick={() => setReassign(false)}>
                Hủy bỏ
              </Button>
            </div>
          </div>
        </Modal>
      </div>
    </AuthGuard>
  );
}
