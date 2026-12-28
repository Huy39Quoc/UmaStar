import type { FolioProps } from "@/interfaces/customer";

/** Một phần của trang: tên bên trái, nội dung bên phải. */
export function Folio({ id, title, aside, children }: FolioProps) {
  return (
    <section id={id} className="grid scroll-mt-24 gap-x-12 gap-y-5 border-t border-border py-10 first:border-t-0 lg:grid-cols-[minmax(0,4fr)_minmax(0,8fr)] lg:py-14">
      <div>
        <h2 className="font-display text-[28px] leading-[1.15] tracking-[-0.015em] sm:text-[32px]">{title}</h2>
        {aside && <div className="mt-3 text-[15px] leading-relaxed text-muted-foreground">{aside}</div>}
      </div>
      <div className="min-w-0">{children}</div>
    </section>
  );
}
