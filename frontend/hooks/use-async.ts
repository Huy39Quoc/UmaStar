"use client";

import { useCallback, useEffect, useState } from "react";

/**
 * Tải dữ liệu theo `key`: đổi key hoặc gọi reload thì tải lại.
 * Kết quả trễ của lần tải cũ bị bỏ qua.
 */
export function useAsync<T>(load: () => Promise<T>, key: string) {
  const [version, setVersion] = useState(0);
  const token = `${key}#${version}`;
  const [result, setResult] = useState<{ token: string; data?: T; error?: string }>({ token: "" });

  useEffect(() => {
    let stale = false;
    load().then(
      (data) => {
        if (!stale) setResult({ token, data });
      },
      (error: unknown) => {
        if (!stale) {
          setResult({ token, error: error instanceof Error ? error.message : "Không tải được dữ liệu" });
        }
      },
    );
    return () => {
      stale = true;
    };
    // `load` được tạo lại mỗi lần render; `token` mới là thứ quyết định khi nào tải lại.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token]);

  const reload = useCallback(() => setVersion((v) => v + 1), []);
  const current = result.token === token;

  return {
    data: result.data,
    error: current ? (result.error ?? null) : null,
    loading: !current,
    reload,
  };
}
