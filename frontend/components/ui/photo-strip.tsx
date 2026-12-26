"use client";

import { useCallback, useRef, useState } from "react";
import { ChevronLeft, ChevronRight } from "lucide-react";
import type { PhotoStripProps } from "@/interfaces/photo";

const ARROW =
  "absolute top-1/2 flex h-8 w-8 -translate-y-1/2 items-center justify-center rounded-full border border-border-subtle bg-uma-white shadow-md";

/** Một hàng ảnh, mỗi lượt 2 ảnh; nhiều hơn thì có mũi tên trượt từng cặp. */
export function PhotoStrip({ urls }: PhotoStripProps) {
  const strip = useRef<HTMLDivElement | null>(null);
  const [more, setMore] = useState({ back: false, next: false });

  const measure = useCallback(() => {
    const element = strip.current;
    if (!element) return;
    const back = element.scrollLeft > 1;
    const next = element.scrollLeft + element.clientWidth < element.scrollWidth - 1;
    setMore((old) => (old.back === back && old.next === next ? old : { back, next }));
  }, []);

  const attach = useCallback(
    (element: HTMLDivElement | null) => {
      strip.current = element;
      if (!element) return;
      const observer = new ResizeObserver(measure);
      observer.observe(element);
      return () => observer.disconnect();
    },
    [measure],
  );

  const move = (direction: 1 | -1) =>
    strip.current?.scrollBy({ left: direction * (strip.current.clientWidth + 19), behavior: "smooth" });

  return (
    <div className="relative">
      <div ref={attach} onScroll={measure} className="flex snap-x snap-mandatory gap-[19px] overflow-x-auto [scrollbar-width:none]">
        {urls.map((url, index) => (
          <a
            key={`${url}-${index}`}
            href={url}
            target="_blank"
            rel="noreferrer"
            aria-label={`Ảnh ${index + 1} trên ${urls.length}`}
            className="relative block h-[102px] w-[calc((100%-19px)/2)] shrink-0 snap-start overflow-hidden rounded-[9px] border border-[var(--glass-border)] bg-cover bg-center"
            style={{ backgroundImage: `url("${encodeURI(url)}")` }}
          >
            <span className="absolute bottom-1.5 left-1.5 rounded-[5px] border border-border-subtle bg-uma-white/80 px-2 py-[3px] text-xs font-medium">
              {index + 1}/{urls.length}
            </span>
          </a>
        ))}
        {/* Số ảnh lẻ: chừa một ô trống để lượt cuối chỉ còn ảnh cuối. */}
        {urls.length > 2 && urls.length % 2 === 1 && <div aria-hidden="true" className="w-[calc((100%-19px)/2)] shrink-0" />}
      </div>
      {more.back && (
        <button type="button" aria-label="Ảnh trước" onClick={() => move(-1)} className={`${ARROW} left-1.5`}>
          <ChevronLeft className="h-4 w-4" />
        </button>
      )}
      {more.next && (
        <button type="button" aria-label="Ảnh sau" onClick={() => move(1)} className={`${ARROW} right-1.5`}>
          <ChevronRight className="h-4 w-4" />
        </button>
      )}
    </div>
  );
}
