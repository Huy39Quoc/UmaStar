import type { BarChartProps } from "@/interfaces/staff";

export function BarChart({ title, bars }: BarChartProps) {
  const max = Math.max(1, ...bars.map((bar) => bar.value));
  return (
    <figure className="space-y-4 rounded-[15px] border bg-card px-5 py-[17px]">
      <figcaption className="text-[15px] font-semibold">{title}</figcaption>
      <ul className="flex h-[175px] items-end justify-around gap-2">
        {bars.map((bar) => (
          <li key={bar.label} className="flex flex-col items-center gap-1.5 text-xs">
            <span className="font-medium tabular-nums">{bar.text}</span>
            <span
              aria-hidden="true"
              className="w-[22px] rounded-full bg-gradient-to-b from-[#e8955a] to-[#a9859c]"
              style={{ height: `${Math.max(4, (bar.value / max) * 130)}px` }}
            />
            <span className="text-muted-foreground">{bar.label}</span>
          </li>
        ))}
      </ul>
    </figure>
  );
}
