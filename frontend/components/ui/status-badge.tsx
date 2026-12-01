import {
  AlertTriangle,
  CheckCircle2,
  CircleDot,
  Clock,
  Info,
  ShieldAlert,
} from "lucide-react";
import type { StatusTone } from "@/lib/format";
import { cn } from "@/lib/utils";

export interface StatusBadgeProps {
  label: string;
  tone?: StatusTone;
  code?: string;
  showCode?: boolean;
  className?: string;
}

const TONE_STYLES: Record<StatusTone, string> = {
  success:
    "text-[var(--status-success-fg)] bg-[var(--status-success-bg)] border-[var(--status-success-border)]",
  info: "text-[var(--status-info-fg)] bg-[var(--status-info-bg)] border-[var(--status-info-border)]",
  warning:
    "text-[var(--status-warning-fg)] bg-[var(--status-warning-bg)] border-[var(--status-warning-border)]",
  danger:
    "text-[var(--status-danger-fg)] bg-[var(--status-danger-bg)] border-[var(--status-danger-border)]",
  inspection:
    "text-[var(--status-inspection-fg)] bg-[var(--status-inspection-bg)] border-[var(--status-inspection-border)]",
  neutral:
    "text-[var(--status-neutral-fg)] bg-[var(--status-neutral-bg)] border-[var(--status-neutral-border)]",
};

function StatusIcon({ tone }: { tone: StatusTone }) {
  const iconClass = "h-3.5 w-3.5 shrink-0";
  switch (tone) {
    case "success":
      return <CheckCircle2 className={iconClass} aria-hidden="true" />;
    case "info":
      return <Info className={iconClass} aria-hidden="true" />;
    case "warning":
      return <Clock className={iconClass} aria-hidden="true" />;
    case "danger":
      return <AlertTriangle className={iconClass} aria-hidden="true" />;
    case "inspection":
      return <ShieldAlert className={iconClass} aria-hidden="true" />;
    case "neutral":
    default:
      return <CircleDot className={iconClass} aria-hidden="true" />;
  }
}

export function StatusBadge({
  label,
  tone = "neutral",
  code,
  showCode = false,
  className,
}: StatusBadgeProps) {
  return (
    <span
      className={cn(
        "inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-xs font-medium leading-5",
        TONE_STYLES[tone],
        className,
      )}
    >
      <StatusIcon tone={tone} />
      <span>{label}</span>
      {showCode && code && (
        <span className="font-mono text-[11px] opacity-75">· {code}</span>
      )}
    </span>
  );
}
