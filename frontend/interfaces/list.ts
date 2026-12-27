import type { ReactNode } from "react";

export interface ListColumn<T> {
  header: ReactNode;
  /** Một cột của CSS grid, ví dụ "128px" hoặc "minmax(220px,1fr)". */
  width: string;
  cell: (row: T) => ReactNode;
  className?: string;
  headerClassName?: string;
  /** Sắp xếp ngay trên trình duyệt theo giá trị này (bảng đã có đủ dữ liệu). */
  sortValue?: (row: T) => string | number;
  /** Tên trường máy chủ cho phép sắp xếp; dùng cùng `serverSort`. */
  sortKey?: string;
}

export interface ListTableProps<T> {
  columns: ListColumn<T>[];
  rows: T[];
  rowKey: (row: T) => string;
  /** Có đường dẫn thì cả dòng là một liên kết. */
  rowHref?: (row: T) => string;
  /** Bấm vào dòng để chọn, dùng khi chi tiết hiện ngay trên trang. */
  onRowClick?: (row: T) => void;
  selectedKey?: string;
  minWidth: number;
  /** Đơn vị đếm ở chân bảng: "đơn", "phương tiện"... */
  noun: string;
  loading?: boolean;
  error?: string | null;
  onRetry?: () => void;
  emptyText: string;
  /** Sắp xếp do máy chủ làm, dạng "trường,asc|desc". */
  serverSort?: { value: string; onChange: (sort: string) => void };
  /** Phân trang từ máy chủ; bỏ trống thì bảng tự chia trang trên `rows`. */
  paging?: { page: number; totalPages: number; total: number; onChange: (page: number) => void };
}

export interface PaginationProps {
  page: number;
  totalPages: number;
  onChange: (page: number) => void;
}

export interface FilterBarProps {
  tabs?: ReactNode;
  search: { value: string; onChange: (value: string) => void; label: string; placeholder: string };
  children?: ReactNode;
}

export interface FilterSelectProps {
  label: string;
  value: string;
  onChange: (value: string) => void;
  /** Lựa chọn đầu tiên là "tất cả", giá trị rỗng. */
  allLabel: string;
  options: { value: string; label: string }[];
  className?: string;
}
