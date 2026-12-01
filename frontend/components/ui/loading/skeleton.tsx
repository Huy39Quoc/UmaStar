import type { HTMLAttributes } from "react";
import { cn } from "@/lib/utils";

export interface SkeletonProps extends HTMLAttributes<HTMLDivElement> {
  variant?: "rect" | "text" | "circular";
}

/**
 * Base skeleton placeholder using semantic --muted surface.
 * Animation automatically pauses under prefers-reduced-motion.
 */
export function Skeleton({
  className,
  variant = "rect",
  ...props
}: SkeletonProps) {
  return (
    <div
      aria-hidden="true"
      className={cn(
        "animate-pulse bg-muted",
        variant === "circular" && "rounded-full",
        variant === "text" && "h-4 rounded-md",
        variant === "rect" && "rounded-lg",
        className,
      )}
      {...props}
    />
  );
}

export function CardSkeleton({
  lines = 3,
  className,
}: {
  lines?: number;
  className?: string;
}) {
  return (
    <div
      aria-hidden="true"
      className={cn(
        "rounded-xl border border-border bg-card p-5 space-y-4",
        className,
      )}
    >
      <div className="space-y-2">
        <Skeleton variant="text" className="h-3 w-28" />
        <Skeleton variant="text" className="h-5 w-48" />
      </div>
      <div className="space-y-2.5 pt-1">
        {Array.from({ length: lines }).map((_, idx) => (
          <Skeleton
            key={idx}
            variant="text"
            className={cn("h-4", idx === lines - 1 ? "w-2/3" : "w-full")}
          />
        ))}
      </div>
    </div>
  );
}

export function TableSkeleton({
  rows = 5,
  columns = 5,
  className,
}: {
  rows?: number;
  columns?: number;
  className?: string;
}) {
  return (
    <div
      role="status"
      aria-label="Đang tải danh sách"
      aria-busy="true"
      className={cn(
        "overflow-hidden rounded-xl border border-border bg-card",
        className,
      )}
    >
      {/* Header row */}
      <div className="grid gap-4 border-b border-border bg-muted/40 px-4 py-3 sm:grid-flow-col sm:auto-cols-fr">
        {Array.from({ length: columns }).map((_, idx) => (
          <Skeleton key={idx} variant="text" className="h-3.5 w-20" />
        ))}
      </div>
      {/* Data rows (48–56px density per DESIGN.md §7) */}
      <div className="divide-y divide-border-subtle">
        {Array.from({ length: rows }).map((_, rowIdx) => (
          <div
            key={rowIdx}
            className="grid min-h-[52px] items-center gap-4 px-4 py-3 sm:grid-flow-col sm:auto-cols-fr"
          >
            {Array.from({ length: columns }).map((_, colIdx) => (
              <Skeleton
                key={colIdx}
                variant="text"
                className={cn(
                  "h-4",
                  colIdx === 0 ? "w-28" : colIdx === columns - 1 ? "w-16" : "w-full",
                )}
              />
            ))}
          </div>
        ))}
      </div>
    </div>
  );
}

/** Page-level skeleton for authenticated AppShell routes (loading.tsx) */
export function PageSkeleton() {
  return (
    <div
      role="status"
      aria-label="Đang tải trang"
      aria-busy="true"
      className="space-y-6"
    >
      <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
        <div className="space-y-2">
          <Skeleton variant="text" className="h-7 w-60" />
          <Skeleton variant="text" className="h-4 w-80 max-w-full" />
        </div>
        <Skeleton className="h-6 w-32 rounded-full" />
      </div>

      {/* Live corridor / primary panel skeleton */}
      <div className="rounded-xl border border-border bg-card p-6 space-y-4">
        <Skeleton variant="text" className="h-3.5 w-36" />
        <Skeleton variant="text" className="h-6 w-96 max-w-full" />
        <Skeleton variant="text" className="h-4 w-full max-w-2xl" />
      </div>

      <div className="grid gap-5 md:grid-cols-2">
        <CardSkeleton lines={4} />
        <CardSkeleton lines={4} />
      </div>
    </div>
  );
}
