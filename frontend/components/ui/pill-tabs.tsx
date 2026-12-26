import type { PillTabsProps } from "@/interfaces/staff";
import { PILL } from "@/lib/figma-classes";
import { cn } from "@/lib/utils";

export function PillTabs<T extends string>({ value, options, onChange }: PillTabsProps<T>) {
  return (
    <div role="tablist" className="flex flex-wrap gap-1">
      {options.map((option) => (
        <button
          key={option.value}
          type="button"
          role="tab"
          aria-selected={value === option.value}
          onClick={() => onChange(option.value)}
          className={cn(PILL, value === option.value && "bg-primary text-primary-foreground")}
        >
          {option.label}
          {option.count !== undefined && <span>{option.count}</span>}
        </button>
      ))}
    </div>
  );
}
