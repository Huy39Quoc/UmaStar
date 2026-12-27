"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { ArrowDown, ArrowUp, ArrowUpDown, RefreshCw } from "lucide-react";
import { Skeleton } from "@/components/ui/loading/skeleton";
import { Pagination } from "@/components/ui/pagination";
import type { ListTableProps } from "@/interfaces/list";
import { BODY_ROW, HEAD_ROW } from "@/lib/figma-classes";
import { cn } from "@/lib/utils";

const PAGE_SIZE = 10;

/**
 * Bảng danh sách dùng chung. Từ `lg` thẻ bảng luôn cao hết phần còn lại của khung (ít dòng thì để trống),
 * hàng tên cột và chân bảng đứng yên, chỉ các dòng cuộn.
 */
export function ListTable<T>({ columns, rows, rowKey, rowHref, onRowClick, selectedKey, minWidth, noun, loading, error, onRetry, emptyText, paging, serverSort }: ListTableProps<T>) {
  const router = useRouter();
  const [localPage, setLocalPage] = useState(0);
  const [localSort, setLocalSort] = useState("");
  const [spinning, setSpinning] = useState(false);
  const sort = serverSort?.value ?? localSort;
  const [sortField, direction] = sort.split(",");
  // Bảng tự sắp xếp thì định danh cột là vị trí của nó.
  const fieldOf = (index: number) => columns[index].sortKey ?? (columns[index].sortValue ? String(index) : null);
  const totalPages = Math.max(paging ? paging.totalPages : Math.ceil(rows.length / PAGE_SIZE), 1);
  const page = paging ? paging.page : Math.min(localPage, totalPages - 1);
  const sortValue = serverSort ? undefined : columns[Number(sortField || -1)]?.sortValue;
  const sorted = sortValue
    ? [...rows].sort((a, b) => {
        const [x, y] = [sortValue(a), sortValue(b)];
        const order = typeof x === "number" && typeof y === "number" ? x - y : String(x).localeCompare(String(y), "vi", { numeric: true });
        return direction === "desc" ? -order : order;
      })
    : rows;

  function toggleSort(field: string) {
    const next = `${field},${sort === `${field},asc` ? "desc" : "asc"}`;
    if (serverSort) return serverSort.onChange(next);
    setLocalSort(next);
    setLocalPage(0);
  }

  function refresh() {
    // Đang sắp theo một cột thì trả về thứ tự mặc định (máy chủ nhận chuỗi rỗng).
    if (columns.some((_column, index) => fieldOf(index) === sortField)) {
      if (serverSort) serverSort.onChange("");
      else {
        setLocalSort("");
        setLocalPage(0);
      }
    }
    onRetry?.();
    // Giữ icon xoay một nhịp để thấy là đã bấm, kể cả khi dữ liệu về ngay.
    setSpinning(true);
    setTimeout(() => setSpinning(false), 600);
  }

  const shown = paging ? rows : sorted.slice(page * PAGE_SIZE, (page + 1) * PAGE_SIZE);
  const template = { gridTemplateColumns: columns.map((column) => column.width).join(" ") };
  const rowClass = cn(BODY_ROW, "min-h-[52px]");
  const busy = loading || spinning;

  return (
    <section className="flex flex-col overflow-x-auto rounded-[15px] border bg-card p-[17px] lg:min-h-0 lg:flex-1">
      <div className="flex flex-col lg:min-h-0 lg:flex-1" style={{ minWidth }}>
        <div className={HEAD_ROW} style={template}>
          {columns.map((column, index) => {
            const field = fieldOf(index);
            const active = field !== null && field === sortField;
            const Icon = !active ? ArrowUpDown : direction === "asc" ? ArrowUp : ArrowDown;
            return (
              <span key={index} className={column.headerClassName}>
                {field === null ? (
                  column.header
                ) : (
                  <button
                    type="button"
                    onClick={() => toggleSort(field)}
                    className={cn(
                      "-mx-1.5 inline-flex items-center gap-1 rounded-md px-1.5 py-0.5 text-left ",
                      // Hai nền hover loại trừ nhau: `cn` không gộp class, để chung thì nền trắng thắng và chữ trắng bị chìm.
                      active ? "bg-primary font-semibold text-primary-foreground" : "hover:bg-uma-white/70",
                    )}
                  >
                    {column.header}
                    <Icon className={cn("h-3 w-3 shrink-0", !active && "opacity-40")} aria-hidden="true" />
                    {active && <span className="sr-only">, đang {direction === "asc" ? "tăng dần" : "giảm dần"}</span>}
                  </button>
                )}
              </span>
            );
          })}
        </div>

        {/* Lề âm chừa chỗ cho thanh cuộn để cột không lệch so với hàng tên cột. */}
        <div className="lg:-mr-[11px] lg:min-h-0 lg:flex-1 lg:overflow-y-auto lg:[scrollbar-gutter:stable] lg:[scrollbar-width:thin]">
          {busy && (
            <div role="status" aria-label="Đang tải dữ liệu">
              {Array.from({ length: shown.length || 5 }, (_, i) => (
                <div key={i} className={rowClass} style={template}>
                  {columns.map((_column, index) => (
                    <Skeleton key={index} variant="text" className="w-3/4" />
                  ))}
                </div>
              ))}
            </div>
          )}
          {!busy && shown.map((row) => {
            const cells = columns.map((column, index) => (
              <span key={index} className={column.className}>
                {column.cell(row)}
              </span>
            ));
            const href = rowHref?.(row);
            return href ? (
              <Link
                key={rowKey(row)}
                href={href}
                onMouseEnter={() => router.prefetch(href)}
                className={cn(rowClass, "hover:bg-uma-white/50")}
                style={template}
              >
                {cells}
              </Link>
            ) : onRowClick ? (
              <button
                type="button"
                key={rowKey(row)}
                onClick={() => onRowClick(row)}
                aria-pressed={rowKey(row) === selectedKey}
                // Hai nền loại trừ nhau vì `cn` không gộp class.
                className={cn(rowClass, "w-full text-left", rowKey(row) === selectedKey ? "bg-uma-white/80" : "hover:bg-uma-white/50")}
                style={template}
              >
                {cells}
              </button>
            ) : (
              <div key={rowKey(row)} className={rowClass} style={template}>
                {cells}
              </div>
            );
          })}
          {!busy && error && (
            <p className="px-[13px] py-6 text-sm">
              {error}{" "}
              <button type="button" onClick={onRetry} className="font-semibold underline">
                Thử lại
              </button>
            </p>
          )}
          {!busy && !error && shown.length === 0 && <p className="px-[13px] py-6 text-sm text-muted-foreground">{emptyText}</p>}
        </div>

        <div className="flex flex-wrap items-center justify-between gap-2 px-[13px] pt-[13px]">
          <div className="flex items-center gap-2.5">
            {onRetry && (
              <button
                type="button"
                onClick={refresh}
                disabled={busy}
                className="flex h-[30px] items-center gap-1.5 rounded-md border border-input bg-uma-white/80 px-2.5 text-xs font-medium disabled:opacity-60"
              >
                <RefreshCw className={cn("h-3.5 w-3.5", busy && "animate-spin")} aria-hidden="true" />
                Làm mới
              </button>
            )}
            <p className="text-xs text-muted-foreground">
              Hiển thị {shown.length} trong {paging ? paging.total : rows.length} {noun} · Trang {page + 1} / {totalPages}
            </p>
          </div>
          <Pagination page={page} totalPages={totalPages} onChange={paging ? paging.onChange : setLocalPage} />
        </div>
      </div>
    </section>
  );
}
