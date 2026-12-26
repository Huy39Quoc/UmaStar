import type { FilterBarProps } from "@/interfaces/list";
import { CONTROL, FILTER_BAR } from "@/lib/figma-classes";
import { cn } from "@/lib/utils";

/** Thanh tìm kiếm và lọc; tab (nếu có) nằm cùng hàng để mọi màn cao bằng nhau. */
export function FilterBar({ tabs, search, children }: FilterBarProps) {
  return (
    <div className={FILTER_BAR}>
      {tabs}
      <input
        type="search"
        aria-label={search.label}
        placeholder={search.placeholder}
        value={search.value}
        onChange={(e) => search.onChange(e.target.value)}
        className={cn(CONTROL, "w-full", tabs ? "sm:w-[300px]" : "sm:w-[376px]")}
      />
      {children}
    </div>
  );
}
