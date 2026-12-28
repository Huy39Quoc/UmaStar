import { PhotoStrip } from "@/components/ui/photo-strip";
import type { TimelineProps } from "@/interfaces/incident";

export function Timeline({ items }: TimelineProps) {
  return (
    <ol>
      {items.map((item) => (
        <li key={`${item.title}|${item.time}`} className="relative border-l border-border-subtle pb-4 pl-4 last:border-transparent last:pb-0">
          <span aria-hidden="true" className="absolute -left-[5px] top-1 h-[9px] w-[9px] rounded-full bg-primary" />
          <p className="text-[13px] font-semibold">{item.title}</p>
          <p className="text-xs text-muted-foreground">{[item.time, item.by].filter(Boolean).join(" · ")}</p>
          {item.note && <p className="mt-1 text-xs leading-[18px]">{item.note}</p>}
          {item.photoUrl && (
            <div className="mt-1.5">
              <PhotoStrip urls={[item.photoUrl]} />
            </div>
          )}
        </li>
      ))}
    </ol>
  );
}
