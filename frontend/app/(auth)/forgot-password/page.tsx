"use client";

import { useEffect, useState, type FormEvent } from "react";
import Link from "next/link";
import { AlertCircle, CheckCircle2 } from "lucide-react";
import { authApi } from "@/lib/api/auth";
import { ApiError } from "@/lib/api/client";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState("");
  const [loading, setLoading] = useState(false);
  const [cooldownSeconds, setCooldownSeconds] = useState(0);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  useEffect(() => {
    if (cooldownSeconds <= 0) return;
    const timer = window.setInterval(() => {
      setCooldownSeconds((prev) => (prev <= 1 ? 0 : prev - 1));
    }, 1000);
    return () => window.clearInterval(timer);
  }, [cooldownSeconds]);

  async function handleSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (cooldownSeconds > 0) return;

    setErrorMessage(null);
    setFieldErrors({});
    setSuccessMessage(null);
    setLoading(true);

    try {
      const res = await authApi.forgotPassword({
        email: email.trim(),
      });
      setSuccessMessage(res.message);
      setCooldownSeconds(60);
    } catch (err) {
      if (err instanceof ApiError) {
        if (err.errors) {
          setFieldErrors(err.errors);
        }
        if (err.status === 429 || err.code === 611) {
          setCooldownSeconds(60);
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
          Quên mật khẩu
        </h2>
        <p className="text-sm text-muted-foreground">
          Nhập email tài khoản của bạn. Nếu email tồn tại, hệ thống sẽ gửi mã
          đặt lại mật khẩu (hiệu lực 30 phút).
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

      {successMessage && (
        <div
          role="status"
          className="flex items-start gap-2.5 rounded-[10px] border border-[var(--status-success-border)] bg-[var(--status-success-bg)] p-3 text-sm text-[var(--status-success-fg)]"
        >
          <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
          <div className="space-y-1">
            <p>{successMessage}</p>
            <p className="text-xs opacity-90">
              Đã có mã đặt lại mật khẩu?{" "}
              <Link
                href="/reset-password"
                className="font-semibold underline underline-offset-4"
              >
                Nhập mã ngay
              </Link>
            </p>
          </div>
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4" noValidate>
        <Input
          label="Email"
          type="email"
          name="email"
          autoComplete="email"
          placeholder="an@club.vn"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          error={fieldErrors.email}
          required
        />

        <Button
          type="submit"
          size="lg"
          loading={loading}
          disabled={cooldownSeconds > 0}
          className="w-full"
        >
          {cooldownSeconds > 0
            ? `Gửi lại sau ${cooldownSeconds}s`
            : "Gửi hướng dẫn đặt lại mật khẩu"}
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
          href="/reset-password"
          className="text-muted-foreground hover:text-foreground transition-colors"
        >
          Đã có mã reset?
        </Link>
      </div>
    </div>
  );
}
