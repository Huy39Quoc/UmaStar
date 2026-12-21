"use client";

import { useEffect } from "react";
import { AlertTriangle } from "lucide-react";
import { Button } from "@/components/ui/button";

export default function AppErrorBoundary({
  error,
  retry,
}: {
  error: unknown;
  retry: () => void;
}) {
  useEffect(() => {
    console.error("App route error:", error);
  }, [error]);

  const message =
    error instanceof Error
      ? error.message
      : "Vui lòng thử tải lại hoặc kiểm tra kết nối tới máy chủ.";

  return (
    <div className="flex min-h-[50vh] flex-col items-center justify-center rounded-xl border border-border bg-card p-8 text-center">
      <div className="mb-3 flex h-12 w-12 items-center justify-center rounded-full bg-[var(--status-danger-bg)] text-[var(--status-danger-fg)]">
        <AlertTriangle className="h-6 w-6" aria-hidden="true" />
      </div>
      <h2 className="text-lg font-semibold text-foreground">
        Đã xảy ra lỗi khi tải trang
      </h2>
      <p className="mt-1 max-w-md text-sm text-muted-foreground">{message}</p>
      <Button onClick={() => retry()} className="mt-5">
        Thử lại
      </Button>
    </div>
  );
}
