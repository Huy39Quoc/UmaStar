import type { FactListProps } from "@/interfaces/customer";

export function FactList({ items }: FactListProps) {
  return (
    <dl className="grid grid-cols-2 gap-x-6 gap-y-5 border-t border-border pt-5 lg:grid-cols-4">
      {items.map((item) => (
        <div key={item.label} className="min-w-0">
          <dt className="text-sm text-muted-foreground">{item.label}</dt>
          <dd className="mt-0.5 text-base font-semibold tabular-nums">{item.value}</dd>
        </div>
      ))}
    </dl>
  );
}
