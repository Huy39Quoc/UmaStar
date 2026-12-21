"use client";

import { useEffect } from "react";
import "./globals.css";

export default function GlobalError({
  error,
  retry,
}: {
  error: unknown;
  retry: () => void;
}) {
  useEffect(() => {
    console.error("Global root error:", error);
  }, [error]);

  return (
    <html lang="vi">
      <body className="flex min-h-screen flex-col items-center justify-center bg-background px-6 text-center text-foreground font-sans">
        <title>Lỗi hệ thống | UmaStar</title>
        <p className="font-mono text-xs uppercase tracking-[0.2em] text-muted-foreground">
          System Error
        </p>
        <h1 className="mt-2 text-2xl font-semibold">
          Không thể khởi tạo giao diện UmaStar
        </h1>
        <p className="mt-2 max-w-md text-sm text-muted-foreground">
          {error instanceof Error
            ? error.message
            : "Đã có lỗi nghiêm trọng xảy ra ở tầng ứng dụng."}
        </p>
        <button
          type="button"
          onClick={() => retry()}
          className="mt-6 inline-flex h-10 items-center rounded-[10px] bg-primary px-5 text-sm font-medium text-primary-foreground cursor-pointer"
        >
          Tải lại ứng dụng
        </button>
      </body>
    </html>
  );
}
