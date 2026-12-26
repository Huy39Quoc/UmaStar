"use client";

import { useEffect } from "react";
import { X } from "lucide-react";
import { createPortal } from "react-dom";
import type { CustomerDrawerProps } from "@/interfaces/staff";

export function CustomerDrawer({ customer, horses, onClose }: CustomerDrawerProps) {
  useEffect(() => {
    const onKey = (event: KeyboardEvent) => event.key === "Escape" && onClose();
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);

  return createPortal(
    <div className="fixed inset-0 z-50">
      <div aria-hidden="true" onClick={onClose} className="absolute inset-0 bg-uma-obsidian/35" />
      <aside
        role="dialog"
        aria-modal="true"
        aria-label={`Chi tiết khách hàng ${customer.organizationName}`}
        className="absolute inset-y-0 right-0 w-full max-w-[525px] space-y-[18px] overflow-y-auto bg-muted p-6 text-xs"
      >
        <div className="flex items-start justify-between gap-3">
          <h2 className="text-lg font-semibold">Chi tiết Khách hàng · {customer.organizationName}</h2>
          <button type="button" autoFocus onClick={onClose} aria-label="Đóng" className="flex size-9 items-center justify-center">
            <X className="size-4" aria-hidden="true" />
          </button>
        </div>
        <section className="space-y-2 rounded-[10px] border border-[var(--glass-border)] p-3">
          <h3 className="text-[13px] font-semibold">Thông tin tổ chức &amp; Liên hệ</h3>
          <p className="text-muted-foreground">
            Người đại diện: {customer.fullName} · {customer.email}
          </p>
          <p className="font-medium">
            Mã số thuế: {customer.taxCode ?? "—"} · Quốc gia: {customer.country?.name ?? "—"}
          </p>
          <p className="text-muted-foreground">Địa chỉ: {customer.address ?? "—"}</p>
        </section>
        <h3 className="text-[13px] font-semibold">Danh sách Ngựa đua trực thuộc ({horses.length})</h3>
        {horses.map((horse) => (
          <article key={horse.id} className="space-y-1.5 rounded-[10px] border border-[var(--glass-border)] p-3">
            <p className="text-[13px] font-semibold">{[horse.name, horse.breed].filter(Boolean).join(" · ")}</p>
            <p className="w-fit rounded bg-uma-white px-1.5 py-0.5 font-mono">MC-{horse.microchipNo}</p>
            <p className="text-muted-foreground">{horse.weightKg ? `${horse.weightKg} kg` : "Chưa có cân nặng"}</p>
          </article>
        ))}
      </aside>
    </div>,
    document.body,
  );
}
