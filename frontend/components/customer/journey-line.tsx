import type { JourneyLineProps } from "@/interfaces/customer";
import { shortTime } from "@/lib/customer-rules";
import { cn } from "@/lib/utils";

const FOOT = 86;
const height = (t: number) => FOOT - 4 * 66 * t * (1 - t);
const curve = (from: number, to: number) =>
  Array.from({ length: 49 }, (_, i) => from + ((to - from) * i) / 48)
    .map((t) => `${(t * 100).toFixed(2)},${height(t).toFixed(2)}`)
    .join(" ");

/** Đường đi của chuyến: một cung champagne, phần đã qua liền nét, phần còn lại chấm. */
export function JourneyLine({ journey: { nodes, position }, labelled }: JourneyLineProps) {
  if (nodes.length < 2) return null;
  const last = nodes.length - 1;
  const now = Math.min(position / last, 1);
  const passed = nodes[Math.floor(position)];
  const moving = !Number.isInteger(position);
  const caption = moving ? `Đang tới ${nodes[Math.ceil(position)].label}` : passed.label;

  return (
    <figure className="w-full" aria-label={`${caption}. Đã qua ${Math.floor(position) + 1} trên ${nodes.length} mốc.`}>
      <div className="relative h-[120px] sm:h-[150px]" aria-hidden="true">
        <svg viewBox="0 0 100 100" preserveAspectRatio="none" className="absolute inset-0 h-full w-full overflow-visible">
          <polyline points={curve(0, 1)} className="my-line-ahead" />
          <polyline points={curve(0, now)} className="my-line-done" />
        </svg>
        {nodes.map((node, index) => {
          const t = index / last;
          return (
            <span
              key={`${node.label}-${index}`}
              className={cn("absolute h-2.5 w-2.5 -translate-x-1/2 -translate-y-1/2 rounded-full", node.done ? "bg-accent" : "border border-accent bg-background")}
              style={{ left: `${t * 100}%`, top: `${height(t)}%` }}
            />
          );
        })}
        <span className="my-line-now" style={{ left: `${now * 100}%`, top: `${height(now)}%` }} />
        {/* Ở hai đầu thì tên mốc đã nằm sẵn dưới đường. */}
        {!labelled && now > 0 && now < 1 && (
          <span
            className="absolute whitespace-nowrap pb-5 text-sm font-semibold"
            style={{ left: `${now * 100}%`, bottom: `${100 - height(now)}%`, transform: `translateX(-${Math.round(now * 100)}%)` }}
          >
            {caption}
          </span>
        )}
      </div>
      <figcaption className={cn("relative mt-1 text-sm", labelled ? "h-6" : "h-11")} aria-hidden="true">
        {nodes.map((node, index) => {
          const end = index === 0 || index === last;
          if (!labelled && !end) return null;
          return (
            <span
              key={`${node.label}-${index}`}
              // Tên nằm ngay dưới chấm của mốc; hai đầu canh theo mép.
              className={cn("absolute top-0 max-w-[48%]", index === last && "text-right", !end && "hidden -translate-x-1/2 md:block", !node.done && "text-muted-foreground")}
              style={index === last ? { right: 0 } : { left: `${(index / last) * 100}%` }}
            >
              <span className="block truncate font-medium">{node.label}</span>
              {node.detail && <span className="tabular-nums text-muted-foreground">{shortTime(node.detail)}</span>}
            </span>
          );
        })}
      </figcaption>
      {labelled && now > 0 && now < 1 && <p className="mt-3 text-sm font-semibold md:hidden">Đã xong: {caption.toLowerCase()}</p>}
    </figure>
  );
}
