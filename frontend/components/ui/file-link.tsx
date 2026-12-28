"use client";

import type { MouseEvent } from "react";
import type { FileLinkProps } from "@/interfaces/photo";
import { fileService } from "@/services";
import { toast } from "@/stores/toast-store";

/** Mở tệp ở tab mới; tệp cần đăng nhập thì chỉ tải khi bấm. */
export function FileLink({ url, className, children }: FileLinkProps) {
  async function open(event: MouseEvent) {
    if (!fileService.isPrivate(url)) return;
    event.preventDefault();
    // Mở tab ngay trong cú bấm, đợi tải xong mới mở thì trình duyệt chặn.
    const tab = window.open("", "_blank");
    try {
      const src = await fileService.src(url);
      if (tab) tab.location.href = src;
    } catch (cause) {
      tab?.close();
      toast.error("Không mở được tệp", cause instanceof Error ? cause.message : undefined);
    }
  }

  return (
    <a href={url} target="_blank" rel="noreferrer" className={className} onClick={(event) => void open(event)}>
      {children}
    </a>
  );
}
