import type { FilterSelectProps } from "@/interfaces/list";
import { CONTROL } from "@/lib/figma-classes";
import { cn } from "@/lib/utils";

export function FilterSelect({ label, value, onChange, allLabel, options, className }: FilterSelectProps) {
  return (
    <select
      aria-label={label}
      value={value}
      onChange={(e) => onChange(e.target.value)}
      // `cn` không gộp class nên bề rộng mặc định và bề rộng riêng phải loại trừ nhau.
      className={cn(CONTROL, "w-full", className ?? "sm:w-[244px]")}
    >
      <option value="">
        {label}: {allLabel}
      </option>
      {options.map((option) => (
        <option key={option.value} value={option.value}>
          {label}: {option.label}
        </option>
      ))}
    </select>
  );
}
