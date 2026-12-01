import { cn } from "@/lib/utils";

export interface FullPageLoadingProps {
  /** Primary status message shown below the emblem */
  label?: string;
  /** Optional secondary hint */
  description?: string;
  /** 'app' follows active theme; 'cinematic' forces obsidian/champagne surface */
  surface?: "app" | "cinematic";
  /** 'fullscreen' covers viewport; 'contained' fills parent container */
  placement?: "fullscreen" | "contained";
  className?: string;
}

/**
 * Full-page loading state with restrained orbital ring and UmaStar wordmark.
 * Used for initial session hydration or top-level route transitions.
 */
export function FullPageLoading({
  label = "Đang tải dữ liệu...",
  description,
  surface = "app",
  placement = "fullscreen",
  className,
}: FullPageLoadingProps) {
  return (
    <div
      data-theme={surface === "cinematic" ? "cinematic" : undefined}
      role="status"
      aria-live="polite"
      aria-busy="true"
      className={cn(
        "flex flex-col items-center justify-center bg-background px-6 text-center text-foreground",
        placement === "fullscreen" ? "min-h-screen w-full" : "min-h-[60vh] w-full",
        className,
      )}
    >
      <div className="relative flex h-16 w-16 items-center justify-center">
        {/* Quiet orbital track */}
        <span
          aria-hidden="true"
          className="absolute inset-0 rounded-full border border-border"
        />
        {/* Active arc */}
        <span
          aria-hidden="true"
          className="absolute inset-0 animate-spin rounded-full border-2 border-transparent border-t-accent border-r-primary/40"
        />
        <span
          aria-hidden="true"
          className="h-2.5 w-2.5 rounded-full bg-accent"
        />
      </div>

      <p className="mt-5 font-display text-xl font-medium tracking-tight text-foreground">
        UmaStar
      </p>
      <p className="mt-1.5 text-sm font-medium text-foreground/90">{label}</p>
      {description && (
        <p className="mt-1 max-w-sm text-xs text-muted-foreground">
          {description}
        </p>
      )}
    </div>
  );
}
