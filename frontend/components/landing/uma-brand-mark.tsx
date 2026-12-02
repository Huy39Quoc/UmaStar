"use client";

import type { UmaBrandMarkProps } from "@/interfaces/uma-brand-mark";

export function UmaBrandMark({ className }: UmaBrandMarkProps) {
  return (
    <svg viewBox="0 0 38 40" className={className} aria-hidden="true">
      <path d="M7 34C7 22 17 19 16 12L15 4L23 10L29 6L29 15L35 25L29 29L22 24C17 28 19 33 24 36H7Z" />
      <path d="M4 36h28M23 16h2" />
    </svg>
  );
}
