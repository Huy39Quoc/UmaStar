"use client";

import { useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Folio } from "@/components/customer/folio";
import { HorseChoice } from "@/components/customer/horse-choice";
import { PlaceFields } from "@/components/customer/place-fields";
import { Input } from "@/components/ui/input";
import { LoadState } from "@/components/ui/load-state";
import { Textarea } from "@/components/ui/textarea";
import { useAsync } from "@/hooks";
import type { OrderFormProps } from "@/interfaces/customer";
import { BUTTON_OUTLINE, BUTTON_PRIMARY, FIELD, LINK } from "@/lib/customer-classes";
import { horseConflict, horseCountText, MIN_ADVANCE_DAYS, orderProblems, toLocalInput } from "@/lib/customer-rules";
import { DOC_TYPE_LABELS } from "@/lib/format";
import { customerService, managerService } from "@/services";
import { toast } from "@/stores/toast-store";
import type { OrderHorseInput, OrderInput } from "@/types/customer";

const iso = (local: string) => (local ? new Date(local).toISOString() : "");

export function OrderForm({ order }: OrderFormProps) {
  const router = useRouter();
  const lists = useAsync(async () => {
    const [countries, horses, orders] = await Promise.all([customerService.countries(), customerService.horses(), customerService.orders()]);
    return { ...countries, horses, orders };
  }, "order-form");
  const [origin, setOrigin] = useState({ countryId: order?.origin.countryId ?? "", cityId: order?.origin.cityId ?? "", address: order?.origin.address ?? "" });
  const [destination, setDestination] = useState({ countryId: order?.destination.countryId ?? "", cityId: order?.destination.cityId ?? "", address: order?.destination.address ?? "" });
  const [departure, setDeparture] = useState(order ? toLocalInput(order.requestedDeparture) : "");
  const [arrival, setArrival] = useState(order?.requestedArrival ? toLocalInput(order.requestedArrival) : "");
  const [requirements, setRequirements] = useState(order?.specialRequirements ?? "");
  const [horses, setHorses] = useState<OrderHorseInput[]>(
    order?.horses.map(({ horseId, preTransportNote, specialNote, preTransportPhotoUrls }) => ({ horseId, preTransportNote, specialNote, preTransportPhotoUrls })) ?? [],
  );
  const [checked, setChecked] = useState(false);
  const [failure, setFailure] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [earliest] = useState(() => toLocalInput(Date.now() + MIN_ADVANCE_DAYS * 86_400_000 + 3_600_000));
  const rules = useAsync(async () => (destination.countryId ? managerService.regulations(destination.countryId) : []), `rules:${destination.countryId}`);

  if (!lists.data) return <LoadState error={lists.error} onRetry={lists.reload} />;
  const { home, partners, orders, horses: stable } = lists.data;
  if (!stable.length) {
    return (
      <div className="border-t border-border py-12">
        <p className="max-w-[46ch] text-lg leading-relaxed">Bạn chưa có ngựa nào trong chuồng. Thêm hồ sơ ngựa rồi quay lại đặt chuyến.</p>
        <Link href="/my/horses" className={`${BUTTON_PRIMARY} mt-5`}>
          Đăng ký ngựa
        </Link>
      </div>
    );
  }

  const input: OrderInput = {
    originCountryId: origin.countryId,
    originCityId: origin.cityId,
    originAddress: origin.address.trim() || null,
    destCountryId: destination.countryId,
    destCityId: destination.cityId,
    destAddress: destination.address.trim() || null,
    requestedDeparture: iso(departure),
    requestedArrival: iso(arrival) || null,
    specialRequirements: requirements.trim() || null,
    horses,
  };
  // Trong cùng một nước chỉ nhận nước sở tại; tuyến quốc tế chỉ tới nước đối tác, không về nước sở tại.
  const fromHome = home.some((item) => item.id === origin.countryId);
  const destinations = !origin.countryId ? [] : fromHome ? [...home, ...partners] : partners.filter((item) => item.id !== origin.countryId);
  const problems = checked ? orderProblems(input) : {};
  const clash = horses.find((item) => horseConflict(item.horseId, input.requestedDeparture, input.requestedArrival, orders, order?.id ?? null));
  const needed = origin.countryId === destination.countryId ? [] : (rules.data ?? []).filter((rule) => !rule.cityId || rule.cityId === destination.cityId);
  const documents = [...new Set(needed.flatMap((rule) => rule.requiredDocTypes))];
  const quarantine = Math.max(0, ...needed.map((rule) => rule.quarantineDays ?? 0));

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    setChecked(true);
    setFailure(null);
    if (Object.keys(orderProblems(input)).length || clash) {
      // Đợi lỗi hiện ra rồi đưa người dùng tới lỗi đầu tiên.
      requestAnimationFrame(() => form.querySelector('[aria-invalid="true"], [role="alert"]')?.scrollIntoView({ block: "center" }));
      return;
    }
    setBusy(true);
    try {
      const id = await customerService.saveOrder(order?.id ?? null, input);
      toast.success(order ? "Đã lưu thay đổi" : "Đã gửi yêu cầu");
      router.replace(`/my/orders/${id}`);
    } catch (cause) {
      setFailure(cause instanceof Error ? cause.message : "Không gửi được yêu cầu, vui lòng thử lại.");
      setBusy(false);
    }
  }

  return (
    <form onSubmit={(event) => void submit(event)} noValidate className="pb-12">
      <Folio title="Ngựa đi đâu?">
        <div className="space-y-9">
          <PlaceFields
            title="Nơi đón"
            countries={[...home, ...partners]}
            {...origin}
            error={problems.origin}
            onChange={(value) => {
              setOrigin({ ...origin, ...value });
              if (value.countryId) setDestination({ countryId: "", cityId: "", address: "" });
            }}
          />
          <PlaceFields title="Nơi giao" countries={destinations} {...destination} error={problems.destination} onChange={(value) => setDestination({ ...destination, ...value })} />
        </div>
      </Folio>

      <Folio title="Khi nào?" aside={`Đặt trước ít nhất ${MIN_ADVANCE_DAYS} ngày.`}>
        <div className="grid gap-4 sm:grid-cols-2">
          <Input label="Khởi hành" type="datetime-local" required className={FIELD} min={earliest} value={departure} error={problems.departure} onChange={(event) => setDeparture(event.target.value)} />
          <Input label="Mong muốn tới nơi" type="datetime-local" className={FIELD} min={departure || earliest} value={arrival} error={problems.arrival} onChange={(event) => setArrival(event.target.value)} />
        </div>
      </Folio>

      <Folio
        title="Chú ngựa nào đi?"
        aside={
          <Link href="/my/horses" className={`${LINK} text-foreground`}>
            Quản lý chuồng ngựa
          </Link>
        }
      >
        {(problems.horses || (checked && clash)) && (
          <p role="alert" className="mb-5 text-[15px] font-medium text-[var(--status-danger-fg)]">
            {problems.horses ?? "Có ngựa trùng ngày với chuyến khác. Bỏ chọn hoặc đổi ngày đi."}
          </p>
        )}
        <ul className="divide-y divide-border">
          {stable.map((horse) => (
            <HorseChoice
              key={horse.id}
              horse={horse}
              value={horses.find((item) => item.horseId === horse.id)}
              conflict={horseConflict(horse.id, input.requestedDeparture, input.requestedArrival, orders, order?.id ?? null)}
              // Cập nhật theo giá trị mới nhất: ảnh của hai con có thể tải xong cùng lúc.
              onChange={(value) => setHorses((old) => (old.some((item) => item.horseId === horse.id) ? old.flatMap((item) => (item.horseId === horse.id ? (value ?? []) : item)) : value ? [...old, value] : old))}
            />
          ))}
        </ul>
      </Folio>

      <Folio title="Bạn muốn dặn gì thêm?">
        <Textarea label="Yêu cầu chăm sóc" className="text-base" maxLength={5000} value={requirements} onChange={(event) => setRequirements(event.target.value)} />
      </Folio>

      <section data-theme="cinematic" className="my-night rounded-2xl px-6 py-7 text-foreground sm:px-9 sm:py-9">
        <h2 className="font-display text-[28px] leading-tight sm:text-[34px]">
          {destination.cityId && horses.length ? `${horseCountText(horses.length)}, một chuyến đi.` : order ? "Lưu lại đơn." : "Gửi yêu cầu."}
        </h2>
        {documents.length > 0 && (
          <p className="mt-3 max-w-[65ch] text-base leading-relaxed text-foreground/90">
            Nơi đến yêu cầu {documents.map((type) => DOC_TYPE_LABELS[type].toLowerCase()).join(", ")}
            {quarantine > 0 && ` và cách ly ${quarantine} ngày`}.
          </p>
        )}
        {failure && (
          <p role="alert" className="mt-4 text-base font-medium text-[var(--status-danger-fg)]">
            {failure}
          </p>
        )}
        <div className="mt-6 flex flex-wrap gap-3">
          <button type="submit" disabled={busy} className={BUTTON_PRIMARY}>
            {busy ? "Đang gửi..." : order ? "Lưu thay đổi" : "Gửi yêu cầu"}
          </button>
          <Link href={order ? `/my/orders/${order.id}` : "/my/orders"} className={BUTTON_OUTLINE}>
            Quay lại
          </Link>
        </div>
      </section>
    </form>
  );
}
