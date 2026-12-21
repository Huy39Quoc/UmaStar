import type { ReactNode } from "react";
import { Loader2 } from "lucide-react";
import { cn } from "@/lib/utils";

export interface ComponentLoadingProps {
  /** Text displayed next to or below the spinner */
  label?: string;
  size?: "sm" | "md" | "lg";
  /**
   * - 'inline': compact spinner + label inside buttons, headers, or toolbars
   * - 'centered': fills a card/section container calmly
   * - 'overlay': covers a relative parent during background refetching
   */
  layout?: "inline" | "centered" | "overlay";
  className?: string;
}

const SPINNER_SIZES = {
  sm: "h-3.5 w-3.5",
  md: "h-5 w-5",
  lg: "h-7 w-7",
} as const;

export function ComponentLoading({
  label = "Đang tải...",
  size = "md",
  layout = "centered",
  className,
}: ComponentLoadingProps) {
  if (layout === "inline") {
    return (
      <span
        role="status"
        aria-live="polite"
        aria-busy="true"
        className={cn(
          "inline-flex items-center gap-2 text-sm text-muted-foreground",
          className,
        )}
      >
        <Loader2
          className={cn("animate-spin text-primary", SPINNER_SIZES[size])}
          aria-hidden="true"
        />
        {label && <span>{label}</span>}
      </span>
    );
  }

  if (layout === "overlay") {
    return (
      <div
        role="status"
        aria-live="polite"
        aria-busy="true"
        className={cn(
          "absolute inset-0 z-20 flex flex-col items-center justify-center gap-2 rounded-xl bg-card/80 backdrop-blur-[1px] text-center",
          className,
        )}
      >
        <Loader2
          className={cn("animate-spin text-primary", SPINNER_SIZES[size])}
          aria-hidden="true"
        />
        {label && (
          <p className="text-xs font-medium text-foreground">{label}</p>
        )}
      </div>
    );
  }

  return (
    <div
      role="status"
      aria-live="polite"
      aria-busy="true"
      className={cn(
        "flex min-h-[160px] w-full flex-col items-center justify-center gap-2.5 rounded-xl border border-border-subtle bg-card/60 px-4 py-8 text-center",
        className,
      )}
    >
      <Loader2
        className={cn("animate-spin text-primary", SPINNER_SIZES[size])}
        aria-hidden="true"
      />
      {label && (
        <p className="text-sm font-medium text-muted-foreground">{label}</p>
      )}
    </div>
  );
}

/**
 * Convenience wrapper for keeping existing component content mounted
 * while displaying a non-destructive loading overlay during refetch.
 */
export function ComponentLoadingContainer({
  loading,
  label,
  children,
  className,
}: {
  loading: boolean;
  label?: string;
  children: ReactNode;
  className?: string;
}) {
  return (
    <div className={cn("relative", className)}>
      {children}
      {loading && <ComponentLoading layout="overlay" label={label} />}
    </div>
  );
}
