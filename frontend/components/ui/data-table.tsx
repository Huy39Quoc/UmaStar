"use client";

import type { ReactNode } from "react";
import {
  AlertTriangle,
  ArrowDown,
  ArrowUp,
  ArrowUpDown,
  ChevronLeft,
  ChevronRight,
  Inbox,
  Search,
  X,
} from "lucide-react";
import type { PageResponse } from "@/types/api";
import { cn } from "@/lib/utils";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/ui/empty-state";
import {
  ComponentLoadingContainer,
  TableSkeleton,
} from "@/components/ui/loading";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";

export interface DataTableSort {
  key: string;
  direction: "asc" | "desc";
}

export interface DataTableColumn<T> {
  key: string;
  header: ReactNode;
  cell: (row: T, index: number) => ReactNode;
  align?: "left" | "center" | "right";
  sortable?: boolean;
  /** Backend sort field if different from `key` (e.g. `createdAt`) */
  sortKey?: string;
  width?: string;
  headerClassName?: string;
  cellClassName?: string;
}

export interface DataTableProps<T> {
  columns: DataTableColumn<T>[];
  data: T[];
  rowKey: (row: T, index: number) => string;

  /** Initial loading (shows TableSkeleton) */
  loading?: boolean;
  /** Background refetching while keeping current rows mounted */
  refreshing?: boolean;
  /** Error message + optional retry callback */
  error?: string | null;
  onRetry?: () => void;

  /** Search toolbar */
  searchValue?: string;
  onSearchChange?: (value: string) => void;
  searchPlaceholder?: string;
  /** Extra filter controls & right-aligned toolbar actions */
  filters?: ReactNode;
  actions?: ReactNode;

  /** Sorting compatible with Spring Boot `field,asc|desc` */
  sort?: DataTableSort | null;
  onSortChange?: (nextSort: DataTableSort) => void;

  /** Pagination compatible with BE PageResponse<T> */
  pagination?: Pick<
    PageResponse<T>,
    "page" | "size" | "totalElements" | "totalPages" | "first" | "last"
  >;
  onPageChange?: (page: number) => void;
  onPageSizeChange?: (size: number) => void;
  pageSizeOptions?: number[];

  /** Row interaction & selection (v3 Rule #6 navy ring + subtle tint) */
  selectedKey?: string | null;
  onRowClick?: (row: T) => void;

  /** Empty state customization */
  emptyTitle?: string;
  emptyDescription?: string;
  emptyAction?: ReactNode;

  /** Optional max height for sticky header scrolling */
  maxHeightClassName?: string;
  className?: string;
}

const ALIGN_CLASSES = {
  left: "text-left",
  center: "text-center",
  right: "text-right",
} as const;

export function DataTable<T>({
  columns,
  data,
  rowKey,
  loading = false,
  refreshing = false,
  error = null,
  onRetry,
  searchValue,
  onSearchChange,
  searchPlaceholder = "Tìm kiếm...",
  filters,
  actions,
  sort,
  onSortChange,
  pagination,
  onPageChange,
  onPageSizeChange,
  pageSizeOptions = [10, 20, 50, 100],
  selectedKey,
  onRowClick,
  emptyTitle = "Chưa có dữ liệu",
  emptyDescription = "Không tìm thấy bản ghi phù hợp với bộ lọc hiện tại.",
  emptyAction,
  maxHeightClassName,
  className,
}: DataTableProps<T>) {
  const hasToolbar = Boolean(onSearchChange || filters || actions);

  function handleToggleSort(column: DataTableColumn<T>) {
    if (!column.sortable || !onSortChange) return;
    const key = column.sortKey ?? column.key;
    const nextDirection: "asc" | "desc" =
      sort?.key === key && sort.direction === "asc" ? "desc" : "asc";
    onSortChange({ key, direction: nextDirection });
  }

  function renderSortIcon(column: DataTableColumn<T>) {
    if (!column.sortable) return null;
    const key = column.sortKey ?? column.key;
    if (sort?.key !== key) {
      return (
        <ArrowUpDown
          className="h-3.5 w-3.5 opacity-50"
          aria-hidden="true"
        />
      );
    }
    return sort.direction === "asc" ? (
      <ArrowUp className="h-3.5 w-3.5 text-foreground" aria-hidden="true" />
    ) : (
      <ArrowDown className="h-3.5 w-3.5 text-foreground" aria-hidden="true" />
    );
  }

  return (
    <div className={cn("space-y-4", className)}>
      {hasToolbar && (
        <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex flex-1 flex-wrap items-center gap-2.5">
            {onSearchChange && (
              <div className="relative w-full sm:w-72">
                <Search
                  className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground"
                  aria-hidden="true"
                />
                <input
                  type="search"
                  value={searchValue ?? ""}
                  onChange={(e) => onSearchChange(e.target.value)}
                  placeholder={searchPlaceholder}
                  aria-label={searchPlaceholder}
                  className="h-10 w-full rounded-[10px] border border-input bg-card pl-9 pr-8 text-sm text-foreground placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-ring"
                />
                {searchValue && (
                  <button
                    type="button"
                    onClick={() => onSearchChange("")}
                    aria-label="Xóa từ khóa tìm kiếm"
                    className="absolute right-2 top-1/2 -translate-y-1/2 rounded p-1 text-muted-foreground hover:text-foreground"
                  >
                    <X className="h-3.5 w-3.5" />
                  </button>
                )}
              </div>
            )}
            {filters}
          </div>

          {actions && (
            <div className="flex flex-wrap items-center gap-2">{actions}</div>
          )}
        </div>
      )}

      {loading ? (
        <TableSkeleton rows={5} columns={Math.max(columns.length, 3)} />
      ) : error ? (
        <div
          role="alert"
          className="flex flex-col items-center justify-center rounded-xl border border-[var(--status-danger-border)] bg-card px-6 py-10 text-center"
        >
          <div className="mb-3 flex h-11 w-11 items-center justify-center rounded-full bg-[var(--status-danger-bg)] text-[var(--status-danger-fg)]">
            <AlertTriangle className="h-5 w-5" aria-hidden="true" />
          </div>
          <p className="text-sm font-medium text-foreground">{error}</p>
          {onRetry && (
            <Button
              variant="outline"
              size="sm"
              onClick={onRetry}
              className="mt-4"
            >
              Thử tải lại
            </Button>
          )}
        </div>
      ) : data.length === 0 ? (
        <EmptyState
          icon={Inbox}
          title={emptyTitle}
          description={emptyDescription}
          action={emptyAction}
        />
      ) : (
        <ComponentLoadingContainer loading={refreshing} label="Đang cập nhật...">
          <div
            className={cn(
              "overflow-hidden rounded-xl border border-border bg-card shadow-[0_1px_2px_rgba(16,24,40,0.04)]",
              maxHeightClassName && "overflow-y-auto",
              maxHeightClassName,
            )}
          >
            <Table>
              <TableHeader>
                <TableRow>
                  {columns.map((column) => {
                    const align = column.align ?? "left";
                    const sortField = column.sortKey ?? column.key;
                    const isSorted = sort?.key === sortField;
                    const ariaSort = column.sortable
                      ? isSorted
                        ? sort?.direction === "asc"
                          ? "ascending"
                          : "descending"
                        : "none"
                      : undefined;

                    return (
                      <TableHead
                        key={column.key}
                        aria-sort={ariaSort}
                        style={column.width ? { width: column.width } : undefined}
                        className={cn(
                          ALIGN_CLASSES[align],
                          column.headerClassName,
                        )}
                      >
                        {column.sortable && onSortChange ? (
                          <button
                            type="button"
                            onClick={() => handleToggleSort(column)}
                            className={cn(
                              "inline-flex items-center gap-1.5 font-semibold uppercase tracking-wider hover:text-foreground cursor-pointer",
                              align === "right" && "flex-row-reverse",
                            )}
                          >
                            <span>{column.header}</span>
                            {renderSortIcon(column)}
                          </button>
                        ) : (
                          column.header
                        )}
                      </TableHead>
                    );
                  })}
                </TableRow>
              </TableHeader>

              <TableBody>
                {data.map((row, idx) => {
                  const key = rowKey(row, idx);
                  const isSelected = selectedKey === key;

                  return (
                    <TableRow
                      key={key}
                      selected={isSelected}
                      interactive={Boolean(onRowClick)}
                      onClick={onRowClick ? () => onRowClick(row) : undefined}
                    >
                      {columns.map((column) => (
                        <TableCell
                          key={column.key}
                          className={cn(
                            ALIGN_CLASSES[column.align ?? "left"],
                            column.cellClassName,
                          )}
                        >
                          {column.cell(row, idx)}
                        </TableCell>
                      ))}
                    </TableRow>
                  );
                })}
              </TableBody>
            </Table>
          </div>
        </ComponentLoadingContainer>
      )}

      {pagination && pagination.totalElements > 0 && (
        <div className="flex flex-col gap-3 border-t border-border-subtle pt-3 text-xs text-muted-foreground sm:flex-row sm:items-center sm:justify-between">
          <div className="flex flex-wrap items-center gap-3">
            <span className="tabular-nums">
              Trang{" "}
              <strong className="text-foreground">
                {pagination.page + 1}
              </strong>{" "}
              / {Math.max(pagination.totalPages, 1)} · Tổng{" "}
              <strong className="text-foreground">
                {pagination.totalElements}
              </strong>{" "}
              bản ghi
            </span>

            {onPageSizeChange && (
              <label className="inline-flex items-center gap-1.5">
                <span>Hiển thị</span>
                <select
                  value={pagination.size}
                  onChange={(e) => onPageSizeChange(Number(e.target.value))}
                  aria-label="Số dòng mỗi trang"
                  className="h-8 rounded-lg border border-input bg-card px-2 text-xs text-foreground tabular-nums focus:outline-none focus:ring-2 focus:ring-ring"
                >
                  {pageSizeOptions.map((opt) => (
                    <option key={opt} value={opt}>
                      {opt}
                    </option>
                  ))}
                </select>
              </label>
            )}
          </div>

          {onPageChange && (
            <div className="flex items-center gap-2">
              <Button
                variant="outline"
                size="sm"
                disabled={pagination.first}
                onClick={() => onPageChange(Math.max(0, pagination.page - 1))}
                aria-label="Trang trước"
              >
                <ChevronLeft className="h-4 w-4" aria-hidden="true" />
                <span>Trước</span>
              </Button>
              <Button
                variant="outline"
                size="sm"
                disabled={pagination.last}
                onClick={() => onPageChange(pagination.page + 1)}
                aria-label="Trang sau"
              >
                <span>Sau</span>
                <ChevronRight className="h-4 w-4" aria-hidden="true" />
              </Button>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
