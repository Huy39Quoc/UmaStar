"use client";

import { useEffect, useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { AlertCircle } from "lucide-react";
import { authApi } from "@/lib/api/auth";
import { ApiError } from "@/lib/api/client";
import { useAuthStore } from "@/lib/stores/auth-store";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";

export default function LoginPage() {
  const router = useRouter();
  const hasHydrated = useAuthStore((s) => s.hasHydrated);
  const user = useAuthStore((s) => s.user);
  const accessToken = useAuthStore((s) => s.accessToken);

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const [generalError, setGeneralError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    if (hasHydrated && user && accessToken) {
      router.replace("/dashboard");
    }
  }, [hasHydrated, user, accessToken, router]);

  async function handleSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setGeneralError(null);
    setFieldErrors({});
    setLoading(true);

    try {
      await authApi.login({
        email: email.trim(),
        // Password must NOT be trimmed per AUTH_FRONTEND_GUIDE.md §3.1
        password,
      });
      router.replace("/dashboard");
    } catch (err) {
      if (err instanceof ApiError) {
        if (err.errors) {
          setFieldErrors(err.errors);
        }
        setGeneralError(err.message);
      } else {
        setGeneralError("Không thể kết nối tới máy chủ. Vui lòng thử lại.");
      }
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="space-y-6">
      <div className="space-y-2">
        <h2 className="text-2xl font-semibold tracking-tight text-foreground">
          Đăng nhập hệ thống
        </h2>
        <p className="text-sm text-muted-foreground">
          Sử dụng tài khoản nhân viên hoặc khách hàng để truy cập bảng điều hành.
        </p>
      </div>

      {generalError && (
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-[10px] border border-[var(--status-danger-border)] bg-[var(--status-danger-bg)] p-3 text-sm text-[var(--status-danger-fg)]"
        >
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
          <span>{generalError}</span>
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4" noValidate>
        <Input
          label="Email"
          type="email"
          name="email"
          autoComplete="email"
          placeholder="manager@umastar.local"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          error={fieldErrors.email}
          required
        />

        <Input
          label="Mật khẩu"
          type="password"
          name="password"
          autoComplete="current-password"
          placeholder="••••••••"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          error={fieldErrors.password}
          required
        />

        <div className="flex justify-end">
          <Link
            href="/forgot-password"
            className="text-xs font-medium text-muted-foreground hover:text-foreground transition-colors"
          >
            Quên mật khẩu?
          </Link>
        </div>

        <Button type="submit" size="lg" loading={loading} className="w-full">
          Đăng nhập
        </Button>
      </form>

      <div className="flex items-center justify-between border-t border-border-subtle pt-4 text-sm">
        <span className="text-muted-foreground">Khách hàng mới?</span>
        <Link
          href="/register"
          className="font-medium text-foreground underline underline-offset-4 hover:opacity-80"
        >
          Đăng ký tài khoản
        </Link>
      </div>
    </div>
  );
}
