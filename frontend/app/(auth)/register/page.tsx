"use client";

import { useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { AlertCircle, CheckCircle2 } from "lucide-react";
import { authApi } from "@/lib/api/auth";
import { ApiError } from "@/lib/api/client";
import type { CustomerType } from "@/types/domain";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";

export default function RegisterPage() {
  const router = useRouter();

  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [phone, setPhone] = useState("");
  const [organizationName, setOrganizationName] = useState("");
  const [customerType, setCustomerType] = useState<CustomerType>("CLUB");
  const [password, setPassword] = useState("");

  const [loading, setLoading] = useState(false);
  const [generalError, setGeneralError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  async function handleSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setGeneralError(null);
    setFieldErrors({});
    setSuccessMessage(null);
    setLoading(true);

    try {
      const res = await authApi.register({
        fullName: fullName.trim(),
        email: email.trim(),
        password, // Do not trim password per AUTH_FRONTEND_GUIDE.md §3.1
        phone: phone.trim() || null,
        organizationName: organizationName.trim(),
        customerType,
      });
      setSuccessMessage(
        `Đăng ký thành công cho ${res.organizationName}. Đang chuyển về trang đăng nhập...`,
      );
      setTimeout(() => {
        router.push("/login");
      }, 1200);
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
          Đăng ký tài khoản khách hàng
        </h2>
        <p className="text-sm text-muted-foreground">
          Dành cho CLB hoặc cá nhân chủ ngựa. Nhân viên nội bộ được cấp tài
          khoản bởi Quản lý Logistics.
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

      {successMessage && (
        <div
          role="status"
          className="flex items-start gap-2.5 rounded-[10px] border border-[var(--status-success-border)] bg-[var(--status-success-bg)] p-3 text-sm text-[var(--status-success-fg)]"
        >
          <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
          <span>{successMessage}</span>
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4" noValidate>
        <Input
          label="Họ và tên"
          name="fullName"
          placeholder="Nguyễn Văn An"
          value={fullName}
          onChange={(e) => setFullName(e.target.value)}
          error={fieldErrors.fullName}
          required
        />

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

        <div className="grid gap-4 sm:grid-cols-2">
          <Input
            label="Số điện thoại (VN)"
            type="tel"
            name="phone"
            placeholder="0912345678"
            value={phone}
            onChange={(e) => setPhone(e.target.value)}
            error={fieldErrors.phone}
          />

          <Select
            label="Loại khách hàng"
            id="customerType"
            name="customerType"
            value={customerType}
            onChange={(e) => setCustomerType(e.target.value as CustomerType)}
            error={fieldErrors.customerType}
            required
            options={[
              { value: "CLUB", label: "Câu lạc bộ / Tổ chức (CLUB)" },
              { value: "INDIVIDUAL", label: "Cá nhân chủ ngựa (INDIVIDUAL)" },
            ]}
          />
        </div>

        <Input
          label="Tên tổ chức / chủ ngựa"
          name="organizationName"
          placeholder="CLB Thiên Mã"
          value={organizationName}
          onChange={(e) => setOrganizationName(e.target.value)}
          error={fieldErrors.organizationName}
          required
        />

        <Input
          label="Mật khẩu"
          type="password"
          name="password"
          autoComplete="new-password"
          placeholder="Tối thiểu 8 ký tự (hoa, thường, số)"
          hint="8–72 byte UTF-8, có ít nhất 1 chữ hoa, 1 chữ thường và 1 chữ số."
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          error={fieldErrors.password}
          required
        />

        <Button type="submit" size="lg" loading={loading} className="w-full">
          Tạo tài khoản
        </Button>
      </form>

      <div className="flex items-center justify-between border-t border-border-subtle pt-4 text-sm">
        <span className="text-muted-foreground">Đã có tài khoản?</span>
        <Link
          href="/login"
          className="font-medium text-foreground underline underline-offset-4 hover:opacity-80"
        >
          Đăng nhập ngay
        </Link>
      </div>
    </div>
  );
}
