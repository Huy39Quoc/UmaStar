"use client";

import { Suspense, useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { AlertCircle } from "lucide-react";
import { authApi } from "@/lib/api/auth";
import { ApiError } from "@/lib/api/client";
import { toast } from "@/lib/stores/toast-store";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { ComponentLoading } from "@/components/ui/loading";

function ResetPasswordForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const initialToken = searchParams.get("token") ?? "";

  const [token, setToken] = useState(initialToken);
  const [newPassword, setNewPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  async function handleSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setErrorMessage(null);
    setFieldErrors({});
    setLoading(true);

    try {
      await authApi.resetPassword({
        token: token.trim(),
        // Password must NOT be trimmed per AUTH_FRONTEND_GUIDE.md §3.1
        newPassword,
      });
      toast.success(
        "Đặt lại mật khẩu thành công",
        "Vui lòng đăng nhập bằng mật khẩu mới.",
      );
      router.replace("/login");
    } catch (err) {
      if (err instanceof ApiError) {
        if (err.errors) {
          setFieldErrors(err.errors);
        }
        setErrorMessage(err.message);
      } else {
        setErrorMessage("Không thể kết nối tới máy chủ. Vui lòng thử lại.");
      }
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="space-y-6">
      <div className="space-y-2">
        <h2 className="text-2xl font-semibold tracking-tight text-foreground">
          Đặt lại mật khẩu
        </h2>
        <p className="text-sm text-muted-foreground">
          Nhập mã đặt lại mật khẩu (từ email hoặc log dev backend) và mật khẩu
          mới.
        </p>
      </div>

      {errorMessage && (
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-[10px] border border-[var(--status-danger-border)] bg-[var(--status-danger-bg)] p-3 text-sm text-[var(--status-danger-fg)]"
        >
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
          <span>{errorMessage}</span>
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4" noValidate>
        <Input
          label="Mã đặt lại mật khẩu"
          name="token"
          placeholder="Dán mã reset token..."
          value={token}
          onChange={(e) => setToken(e.target.value)}
          error={fieldErrors.token}
          required
        />

        <Input
          label="Mật khẩu mới"
          type="password"
          name="newPassword"
          autoComplete="new-password"
          placeholder="Tối thiểu 8 ký tự (hoa, thường, số)"
          hint="8–72 byte UTF-8, khác mật khẩu cũ, có chữ hoa, chữ thường và chữ số."
          value={newPassword}
          onChange={(e) => setNewPassword(e.target.value)}
          error={fieldErrors.newPassword}
          required
        />

        <Button type="submit" size="lg" loading={loading} className="w-full">
          Xác nhận đặt lại mật khẩu
        </Button>
      </form>

      <div className="flex items-center justify-between border-t border-border-subtle pt-4 text-sm">
        <Link
          href="/login"
          className="font-medium text-foreground underline underline-offset-4 hover:opacity-80"
        >
          Quay lại đăng nhập
        </Link>
        <Link
          href="/forgot-password"
          className="text-muted-foreground hover:text-foreground transition-colors"
        >
          Gửi lại mã
        </Link>
      </div>
    </div>
  );
}

export default function ResetPasswordPage() {
  return (
    <Suspense fallback={<ComponentLoading label="Đang tải biểu mẫu..." />}>
      <ResetPasswordForm />
    </Suspense>
  );
}
