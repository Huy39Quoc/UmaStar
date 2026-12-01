import type {
  HTMLAttributes,
  TableHTMLAttributes,
  TdHTMLAttributes,
  ThHTMLAttributes,
} from "react";
import { cn } from "@/lib/utils";

/**
 * Low-level semantic table primitives styled per DESIGN.md §7 & v3 rules.
 * Can be composed directly for custom layouts (e.g. Specialist document matrix,
 * Incident route diff table) or used via DataTable<T>.
 */
export function Table({
  className,
  ...props
}: TableHTMLAttributes<HTMLTableElement>) {
  return (
    <div className="relative w-full overflow-x-auto">
      <table
        className={cn(
          "w-full border-collapse text-left text-sm text-foreground",
          className,
        )}
        {...props}
      />
    </div>
  );
}

export function TableHeader({
  className,
  ...props
}: HTMLAttributes<HTMLTableSectionElement>) {
  return (
    <thead
      className={cn(
        "sticky top-0 z-10 border-b border-border bg-muted/45 text-xs font-semibold uppercase tracking-wider text-muted-foreground",
        className,
      )}
      {...props}
    />
  );
}

export function TableBody({
  className,
  ...props
}: HTMLAttributes<HTMLTableSectionElement>) {
  return (
    <tbody
      className={cn("divide-y divide-border-subtle bg-card", className)}
      {...props}
    />
  );
}

export interface TableRowProps extends HTMLAttributes<HTMLTableRowElement> {
  selected?: boolean;
  interactive?: boolean;
}

export function TableRow({
  className,
  selected = false,
  interactive = false,
  ...props
}: TableRowProps) {
  return (
    <tr
      aria-selected={selected || undefined}
      className={cn(
        "min-h-[52px] transition-colors",
        interactive && "cursor-pointer hover:bg-muted/35",
        selected &&
          "bg-[var(--selection-bg)] ring-2 ring-inset ring-[var(--selection-ring)]",
        className,
      )}
      {...props}
    />
  );
}

export function TableHead({
  className,
  ...props
}: ThHTMLAttributes<HTMLTableCellElement>) {
  return (
    <th
      className={cn(
        "h-11 whitespace-nowrap px-4 py-2.5 align-middle font-semibold",
        className,
      )}
      {...props}
    />
  );
}

export function TableCell({
  className,
  ...props
}: TdHTMLAttributes<HTMLTableCellElement>) {
  return (
    <td
      className={cn("px-4 py-3.5 align-middle text-sm", className)}
      {...props}
    />
  );
}
