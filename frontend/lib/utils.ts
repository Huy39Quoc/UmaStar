export function cn(
  ...classes: Array<string | false | null | undefined>
): string {
  return classes.filter(Boolean).join(" ");
}

/** Ghép query string, bỏ qua giá trị trống. */
export function toQuery(params: object): string {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== "") search.set(key, String(value));
  });
  const text = search.toString();
  return text ? `?${text}` : "";
}

/** Gom hết các trang (máy chủ trả tối đa 100 dòng mỗi trang) để lọc và đếm đúng trên toàn bộ dữ liệu. */
export async function everyPage<T>(request: (page: number) => Promise<{ content: T[]; totalPages: number }>): Promise<T[]> {
  const first = await request(0);
  const rest = await Promise.all(Array.from({ length: Math.max(first.totalPages - 1, 0) }, (_, i) => request(i + 1)));
  return [first, ...rest].flatMap((result) => result.content);
}

/** Tải bảng dữ liệu đang hiện thành file CSV (Excel đọc được tiếng Việt nhờ BOM). */
export function downloadCsv(name: string, rows: (string | number)[][]) {
  const text = rows.map((row) => row.map((cell) => `"${String(cell).replaceAll('"', '""')}"`).join(",")).join("\r\n");
  const url = URL.createObjectURL(new Blob([`\uFEFF${text}`], { type: "text/csv;charset=utf-8" }));
  const link = document.createElement("a");
  link.href = url;
  link.download = name;
  link.click();
  URL.revokeObjectURL(url);
}
