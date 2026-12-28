"use client";

import { useAsync } from "@/hooks";
import type { StoredPhotoProps } from "@/interfaces/photo";
import { fileService } from "@/services";

/** Ảnh bấm vào mở bản đầy đủ. Ảnh cần đăng nhập được tải trước rồi mới hiện. */
export function StoredPhoto({ url, label, className, children }: StoredPhotoProps) {
  const hidden = fileService.isPrivate(url);
  const { data } = useAsync(async () => (hidden ? fileService.src(url) : null), url);
  const src = hidden ? data : url;

  return (
    <a
      href={src ?? undefined}
      target="_blank"
      rel="noreferrer"
      aria-label={label}
      className={className}
      style={src ? { backgroundImage: `url("${encodeURI(src)}")` } : undefined}
    >
      {children}
    </a>
  );
}
