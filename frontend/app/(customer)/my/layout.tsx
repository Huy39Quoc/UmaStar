import type { ReactNode } from "react";
import { AuthGuard } from "@/components/auth/auth-guard";
import { CustomerNav } from "@/components/customer/customer-nav";
import "./my.css";

export default function CustomerLayout({ children }: { children: ReactNode }) {
  return (
    <AuthGuard allowedRoles={["CUSTOMER"]}>
      <div className="relative isolate flex min-h-screen flex-col pb-[calc(60px+env(safe-area-inset-bottom))] text-foreground md:pb-0">
        {/* Lớp nền đứng yên khi cuộn; không dùng `background-attachment: fixed` vì iPhone không hỗ trợ. */}
        <div aria-hidden="true" className="uma-backdrop fixed inset-0 -z-10 bg-scroll!" />
        <CustomerNav />
        <main className="flex flex-1 flex-col">{children}</main>
      </div>
    </AuthGuard>
  );
}
