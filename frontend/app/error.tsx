"use client";

import { useEffect } from "react";
import Link from "next/link";
import { AlertTriangle } from "lucide-react";
import { Button } from "@/components/ui/button";

export default function RootErrorBoundary({
  error,
  retry,
}: {
  error: unknown;
  retry: () => void;
}) {
  useEffect(() => {
    console.error("Route error:", error);
  }, [error]);

  const message =
    error instanceof Error
      ? error.message
      : "Vui lòng thử tải lại hoặc quay về trang chủ.";

  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-background px-6 text-center text-foreground">
      <div className="mb-4 flex h-12 w-12 items-center justify-center rounded-full bg-[var(--status-danger-bg)] text-[var(--status-danger-fg)]">
        <AlertTriangle className="h-6 w-6" aria-hidden="true" />
      </div>
      <h1 className="font-display text-3xl font-normal">
        Đã xảy ra lỗi ngoài ý muốn
      </h1>
      <p className="mt-2 max-w-md text-sm text-muted-foreground">{message}</p>
      <div className="mt-6 flex flex-wrap items-center justify-center gap-3">
        <Button onClick={() => retry()}>Thử lại</Button>
        <Link
          href="/"
          className="inline-flex h-10 items-center rounded-[10px] border border-border px-4 text-sm font-medium hover:bg-muted/60 transition-colors"
        >
          Trang chủ
        </Link>
      </div>
    </div>
  );
}
