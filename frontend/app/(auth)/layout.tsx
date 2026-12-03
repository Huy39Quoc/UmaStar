import Link from "next/link";
import type { ReactNode } from "react";
import { AuthBrandPanel } from "@/components/auth/auth-brand-panel";
import { UmaBrandMark } from "@/components/landing/uma-brand-mark";
import "./auth.css";

export default function AuthLayout({ children }: { children: ReactNode }) {
  return (
    <div className="grid min-h-screen lg:grid-cols-2">
      {/* Left Brand Showcase — Obsidian / Champagne atmospheric panel */}
      <AuthBrandPanel />

      {/* Right Operational Form Panel — Pearl Ivory */}
      <div className="flex flex-col justify-center bg-background px-6 py-12 text-foreground sm:px-12">
        <div className="mx-auto w-full max-w-md">
          <div className="mb-8 lg:hidden">
            <Link href="/" className="inline-flex items-center gap-2.5">
              <UmaBrandMark className="h-6 w-6 fill-none stroke-accent-text stroke-[1.5]" />
              <span className="font-display text-2xl font-semibold tracking-tight">
                Uma<span className="text-accent-text">Star.</span>
              </span>
            </Link>
          </div>
          {children}
        </div>
      </div>
    </div>
  );
}
