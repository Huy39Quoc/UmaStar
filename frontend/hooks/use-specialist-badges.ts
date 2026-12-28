"use client";

import { useEffect } from "react";
import { useAsync } from "@/hooks/use-async";
import { isInEffect, REGULATIONS_CHANGED } from "@/lib/regulation-rules";
import { managerService } from "@/services";
import { useAuthStore } from "@/stores";

/** Số trên sidebar của Chuyên viên, theo đường dẫn menu. */
export function useSpecialistBadges(pathname: string): Record<string, number> {
  const user = useAuthStore((s) => s.user);
  const id = user?.role === "TRANSPORT_SPECIALIST" ? user.id : "";
  // shortcut: số đơn chỉ tải một lần mỗi phiên vì tốn nhiều yêu cầu, cần API đếm khi backend có.
  const orders = useAsync(async () => (id ? (await managerService.orderDocuments()).filter((row) => row.order.specialist?.id === id).length : null), id);
  const regulations = useAsync(async () => (id ? (await managerService.allRegulations()).filter(isInEffect).length : null), `${id}:${pathname}`);
  const { reload } = regulations;
  useEffect(() => {
    window.addEventListener(REGULATIONS_CHANGED, reload);
    return () => window.removeEventListener(REGULATIONS_CHANGED, reload);
  }, [reload]);

  const badges: Record<string, number> = {};
  if (id && orders.data != null) badges["/documents"] = orders.data;
  if (id && regulations.data != null) badges["/regulations"] = regulations.data;
  return badges;
}
