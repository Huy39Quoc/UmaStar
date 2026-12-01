"use client";

import {
  AlertTriangle,
  CheckCircle2,
  Clock,
  Info,
  X,
} from "lucide-react";
import { useToastStore, type ToastVariant } from "@/lib/stores/toast-store";
import { cn } from "@/lib/utils";

const VARIANT_CLASSES: Record<ToastVariant, string> = {
  success:
    "border-[var(--status-success-border)] bg-card text-foreground",
  error:
    "border-[var(--status-danger-border)] bg-card text-foreground",
  warning:
    "border-[var(--status-warning-border)] bg-card text-foreground",
  info:
    "border-[var(--status-info-border)] bg-card text-foreground",
};

const ICON_BADGE_CLASSES: Record<ToastVariant, string> = {
  success:
    "bg-[var(--status-success-bg)] text-[var(--status-success-fg)]",
  error:
    "bg-[var(--status-danger-bg)] text-[var(--status-danger-fg)]",
  warning:
    "bg-[var(--status-warning-bg)] text-[var(--status-warning-fg)]",
  info:
    "bg-[var(--status-info-bg)] text-[var(--status-info-fg)]",
};

function ToastIcon({ variant }: { variant: ToastVariant }) {
  const cls = "h-4 w-4 shrink-0";
  switch (variant) {
    case "success":
      return <CheckCircle2 className={cls} aria-hidden="true" />;
    case "error":
      return <AlertTriangle className={cls} aria-hidden="true" />;
    case "warning":
      return <Clock className={cls} aria-hidden="true" />;
    case "info":
    default:
      return <Info className={cls} aria-hidden="true" />;
  }
}

export function Toaster() {
  const items = useToastStore((s) => s.items);
  const dismiss = useToastStore((s) => s.dismiss);

  if (items.length === 0) return null;

  return (
    <div
      aria-live="polite"
      aria-label="Thông báo"
      className="pointer-events-none fixed bottom-4 right-4 z-[60] flex w-full max-w-sm flex-col gap-2.5 pl-4 sm:bottom-6 sm:right-6"
    >
      {items.map((item) => (
        <div
          key={item.id}
          role={item.variant === "error" ? "alert" : "status"}
          className={cn(
            "pointer-events-auto flex items-start gap-3 rounded-xl border p-3.5 shadow-lg",
            VARIANT_CLASSES[item.variant],
          )}
        >
          <span
            className={cn(
              "mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-full",
              ICON_BADGE_CLASSES[item.variant],
            )}
          >
            <ToastIcon variant={item.variant} />
          </span>

          <div className="min-w-0 flex-1">
            <p className="text-sm font-medium leading-snug text-foreground">
              {item.title}
            </p>
            {item.description && (
              <p className="mt-0.5 text-xs leading-relaxed text-muted-foreground">
                {item.description}
              </p>
            )}
          </div>

          <button
            type="button"
            onClick={() => dismiss(item.id)}
            aria-label="Đóng thông báo"
            className="flex h-7 w-7 shrink-0 items-center justify-center rounded-md text-muted-foreground hover:bg-muted hover:text-foreground transition-colors cursor-pointer"
          >
            <X className="h-3.5 w-3.5" aria-hidden="true" />
          </button>
        </div>
      ))}
    </div>
  );
}
