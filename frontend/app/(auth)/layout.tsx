import Link from "next/link";
import type { ReactNode } from "react";

export default function AuthLayout({ children }: { children: ReactNode }) {
  return (
    <div className="grid min-h-screen lg:grid-cols-2">
      {/* Left Brand Panel — Obsidian / Midnight */}
      <div
        data-theme="cinematic"
        className="hidden lg:flex flex-col justify-between bg-background p-12 text-foreground border-r border-border"
      >
        <Link href="/" className="flex items-center gap-2.5 w-fit">
          <span className="h-2 w-2 rounded-full bg-accent" />
          <span className="font-display text-2xl font-semibold tracking-tight">
            UmaStar
          </span>
        </Link>

        <div className="max-w-md space-y-4">
          <p className="text-xs font-medium uppercase tracking-[0.22em] text-accent">
            Midnight Equestrian Logistics
          </p>
          <h1 className="font-display text-4xl leading-tight">
            Beyond borders.
            <br />
            With care.
          </h1>
          <p className="text-sm leading-relaxed text-muted-foreground">
            Hệ thống điều hành vận chuyển ngựa đua xuyên quốc gia dành cho
            Quản lý Logistics, Chuyên viên Kiểm dịch, Điều phối viên, Tài xế,
            Nhân viên đi kèm và Khách hàng.
          </p>
        </div>

        <p className="text-xs text-muted-foreground">
          Stateless JWT + Refresh Token Rotation · Zustand Session Store
        </p>
      </div>

      {/* Right Operational Form Panel — Pearl Ivory */}
      <div className="flex flex-col justify-center bg-background px-6 py-12 text-foreground sm:px-12">
        <div className="mx-auto w-full max-w-md">
          <div className="mb-8 lg:hidden">
            <Link href="/" className="inline-flex items-center gap-2">
              <span className="h-2 w-2 rounded-full bg-accent" />
              <span className="font-display text-2xl font-semibold">
                UmaStar
              </span>
            </Link>
          </div>
          {children}
        </div>
      </div>
    </div>
  );
}
