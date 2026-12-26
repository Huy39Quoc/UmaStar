import type { TabsProps } from "@/interfaces/manager";
import { cn } from "@/lib/utils";

export function Tabs<T extends string>({ value, options, onChange }: TabsProps<T>) {
  return (
    <div role="tablist" className="flex flex-wrap gap-2">
      {options.map((option) => (
        <button
          key={option.value}
          type="button"
          role="tab"
          aria-selected={value === option.value}
          onClick={() => onChange(option.value)}
          className={cn(
            "min-h-[44px] rounded-[10px] px-4 text-sm font-medium",
            value === option.value ? "bg-primary text-primary-foreground" : "bg-card",
          )}
        >
          {option.label}
        </button>
      ))}
    </div>
  );
}
