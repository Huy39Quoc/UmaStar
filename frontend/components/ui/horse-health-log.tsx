import { PhotoStrip } from "@/components/ui/photo-strip";
import { StatusBadge } from "@/components/ui/status-badge";
import type { HorseHealthLogProps } from "@/interfaces/staff";
import * as ui from "@/lib/figma-classes";
import { CONDITION_STAGE_LABELS, formatDateTime, HORSE_CONDITION_META } from "@/lib/format";
import { cn } from "@/lib/utils";

/** Nhật ký sức khỏe ngựa trên chuyến, mới nhất ở trên. */
export function HorseHealthLog({ logs }: HorseHealthLogProps) {
  return (
    <section className={cn(ui.CARD, "space-y-2.5 text-xs")}>
      <h2 className="text-[13px] font-semibold">Nhật ký sức khỏe ({logs.length})</h2>
      {logs.length === 0 && <p className="text-muted-foreground">Chưa có bản ghi nào.</p>}
      {logs.map((log) => (
        <article key={log.id} className="space-y-1.5 border-t border-border-subtle pt-2.5">
          <div className="flex flex-wrap items-center gap-2">
            <p className="font-semibold">{log.horseName}</p>
            <StatusBadge dot label={CONDITION_STAGE_LABELS[log.stage]} tone="inspection" />
            <StatusBadge dot {...HORSE_CONDITION_META[log.condition]} />
          </div>
          <p className="font-mono text-muted-foreground">{formatDateTime(log.recordedAt)}</p>
          {log.note && <p>{log.note}</p>}
          <p className="text-muted-foreground">Người ghi: {log.recordedByName}</p>
          {log.photoUrls.length > 0 && <PhotoStrip urls={log.photoUrls} />}
        </article>
      ))}
    </section>
  );
}
