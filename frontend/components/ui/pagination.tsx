import { ChevronLeft, ChevronRight } from "lucide-react";
import type { PaginationProps } from "@/interfaces/list";
import { cn } from "@/lib/utils";

const BUTTON = "flex h-[30px] w-[30px] items-center justify-center rounded-md border font-mono text-xs disabled:opacity-40";
const IDLE = "border-input bg-uma-white/80";

export function Pagination({ page, totalPages, onChange }: PaginationProps) {
  const pages = Math.max(totalPages, 1);
  return (
    <nav aria-label="Phân trang" className="flex gap-1.5">
      <button type="button" aria-label="Trang trước" className={cn(BUTTON, IDLE)} disabled={page === 0} onClick={() => onChange(page - 1)}>
        <ChevronLeft className="h-3.5 w-3.5" />
      </button>
      {Array.from({ length: pages }, (_, i) => (
        <button
          key={i}
          type="button"
          aria-current={i === page ? "page" : undefined}
          className={cn(BUTTON, i === page ? "border-transparent bg-primary text-primary-foreground" : IDLE)}
          onClick={() => onChange(i)}
        >
          {i + 1}
        </button>
      ))}
      <button type="button" aria-label="Trang sau" className={cn(BUTTON, IDLE)} disabled={page + 1 >= pages} onClick={() => onChange(page + 1)}>
        <ChevronRight className="h-3.5 w-3.5" />
      </button>
    </nav>
  );
}
