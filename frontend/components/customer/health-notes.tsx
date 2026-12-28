import { PhotoStrip } from "@/components/ui/photo-strip";
import { StatusBadge } from "@/components/ui/status-badge";
import type { HealthNotesProps } from "@/interfaces/customer";
import { shortTime } from "@/lib/customer-rules";
import { HORSE_CONDITION_META } from "@/lib/format";

export function HealthNotes({ logs }: HealthNotesProps) {
  return (
    <ul className="divide-y divide-border">
      {logs.map((log) => (
        <li key={log.id} className="py-5 first:pt-0 last:pb-0">
          <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
            <p className="text-lg font-semibold">{log.horseName}</p>
            <StatusBadge {...HORSE_CONDITION_META[log.condition]} className="text-[13px]" />
          </div>
          {log.note && <p className="mt-1 max-w-[65ch] text-base leading-relaxed">{log.note}</p>}
          <p className="mt-1 text-sm text-muted-foreground">
            {shortTime(log.recordedAt)}, {log.recordedByName} ghi
          </p>
          {log.photoUrls.length > 0 && (
            <div className="mt-3 max-w-md">
              <PhotoStrip urls={log.photoUrls} />
            </div>
          )}
        </li>
      ))}
    </ul>
  );
}
