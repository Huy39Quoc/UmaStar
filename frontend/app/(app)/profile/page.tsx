"use client";

import { useEffect, useState, type FormEvent } from "react";
import { useRouter } from "next/navigation";
import { AlertCircle, CheckCircle2 } from "lucide-react";
import { ApiError } from "@/api";
import { authService } from "@/services";
import { formatDateTime, ROLE_LABELS, USER_STATUS_META } from "@/lib/format";
import type { UserProfile } from "@/types/domain";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { StatusBadge } from "@/components/ui/status-badge";

export default function ProfilePage() {
  const router = useRouter();
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [fullName, setFullName] = useState("");
  const [phone, setPhone] = useState("");
  const [savingProfile, setSavingProfile] = useState(false);
  const [profileFeedback, setProfileFeedback] = useState<{
    type: "success" | "error";
    text: string;
  } | null>(null);
  const [profileFieldErrors, setProfileFieldErrors] = useState<
    Record<string, string>
  >({});

  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [savingPassword, setSavingPassword] = useState(false);
  const [passwordFeedback, setPasswordFeedback] = useState<{
    type: "success" | "error";
    text: string;
  } | null>(null);
  const [passwordFieldErrors, setPasswordFieldErrors] = useState<
    Record<string, string>
  >({});

  useEffect(() => {
    let active = true;
    authService
      .getProfile()
      .then((data) => {
        if (!active) return;
        setProfile(data);
        setFullName(data.fullName);
        setPhone(data.phone ?? "");
      })
      .catch((err: unknown) => {
        if (!active) return;
        setProfileFeedback({
          type: "error",
          text:
            err instanceof Error ? err.message : "Không thể tải hồ sơ cá nhân",
        });
      });
    return () => {
      active = false;
    };
  }, []);

  async function handleUpdateProfile(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setProfileFeedback(null);
    setProfileFieldErrors({});
    setSavingProfile(true);

    try {
      const updated = await authService.updateProfile({
        fullName: fullName.trim(),
        phone: phone.trim() || null,
      });
      setProfile(updated);
      setProfileFeedback({
        type: "success",
        text: "Đã cập nhật hồ sơ cá nhân.",
      });
    } catch (err) {
      if (err instanceof ApiError) {
        if (err.errors) setProfileFieldErrors(err.errors);
        setProfileFeedback({ type: "error", text: err.message });
      } else {
        setProfileFeedback({
          type: "error",
          text: "Lỗi kết nối khi cập nhật hồ sơ.",
        });
      }
    } finally {
      setSavingProfile(false);
    }
  }

  async function handleChangePassword(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setPasswordFeedback(null);
    setPasswordFieldErrors({});
    setSavingPassword(true);

    try {
      await authService.changePassword({
        currentPassword, // Never trim passwords
        newPassword,
      });
      router.replace("/login");
    } catch (err) {
      if (err instanceof ApiError) {
        if (err.errors) setPasswordFieldErrors(err.errors);
        setPasswordFeedback({ type: "error", text: err.message });
      } else {
        setPasswordFeedback({
          type: "error",
          text: "Lỗi kết nối khi đổi mật khẩu.",
        });
      }
    } finally {
      setSavingPassword(false);
    }
  }

  async function handleLogoutAll() {
    await authService.logoutAll();
    router.replace("/login");
  }

  const statusMeta = profile ? USER_STATUS_META[profile.status] : null;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-[28px] font-semibold tracking-tight text-foreground">
            Hồ sơ cá nhân
          </h1>
          <p className="mt-1 text-sm text-muted-foreground">
            Quản lý thông tin liên hệ và bảo mật tài khoản của bạn.
          </p>
        </div>
        {statusMeta && (
          <StatusBadge
            label={statusMeta.label}
            tone={statusMeta.tone}
            code={statusMeta.code}
            showCode
          />
        )}
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Thông tin cơ bản</CardTitle>
            <CardDescription>
              Email và vai trò do hệ thống quản lý, không thể tự thay đổi.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <form onSubmit={handleUpdateProfile} className="space-y-4" noValidate>
              {profileFeedback && (
                <div
                  role={profileFeedback.type === "error" ? "alert" : "status"}
                  className={
                    profileFeedback.type === "error"
                      ? "flex items-start gap-2 rounded-[10px] border border-[var(--status-danger-border)] bg-[var(--status-danger-bg)] p-3 text-sm text-[var(--status-danger-fg)]"
                      : "flex items-start gap-2 rounded-[10px] border border-[var(--status-success-border)] bg-[var(--status-success-bg)] p-3 text-sm text-[var(--status-success-fg)]"
                  }
                >
                  {profileFeedback.type === "error" ? (
                    <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
                  ) : (
                    <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0" />
                  )}
                  <span>{profileFeedback.text}</span>
                </div>
              )}

              <Input
                label="Email"
                value={profile?.email ?? ""}
                disabled
                readOnly
              />

              <Input
                label="Vai trò"
                value={profile ? ROLE_LABELS[profile.role] : ""}
                disabled
                readOnly
              />

              <Input
                label="Họ và tên"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                error={profileFieldErrors.fullName}
                required
              />

              <Input
                label="Số điện thoại (VN)"
                placeholder="0912345678"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                error={profileFieldErrors.phone}
              />

              {profile && (
                <p className="text-xs text-muted-foreground tabular-nums">
                  Đăng nhập gần nhất: {formatDateTime(profile.lastLoginAt)}
                </p>
              )}

              <Button type="submit" loading={savingProfile}>
                Lưu thay đổi
              </Button>
            </form>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Bảo mật & Đổi mật khẩu</CardTitle>
            <CardDescription>
              Sau khi đổi mật khẩu thành công, toàn bộ phiên đăng nhập sẽ bị thu
              hồi và bạn cần đăng nhập lại.
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-6">
            <form onSubmit={handleChangePassword} className="space-y-4" noValidate>
              {passwordFeedback && (
                <div
                  role="alert"
                  className="flex items-start gap-2 rounded-[10px] border border-[var(--status-danger-border)] bg-[var(--status-danger-bg)] p-3 text-sm text-[var(--status-danger-fg)]"
                >
                  <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
                  <span>{passwordFeedback.text}</span>
                </div>
              )}

              <Input
                label="Mật khẩu hiện tại"
                type="password"
                autoComplete="current-password"
                value={currentPassword}
                onChange={(e) => setCurrentPassword(e.target.value)}
                error={passwordFieldErrors.currentPassword}
                required
              />

              <Input
                label="Mật khẩu mới"
                type="password"
                autoComplete="new-password"
                hint="Từ 8 ký tự – 72 byte, có chữ hoa, chữ thường và chữ số."
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                error={passwordFieldErrors.newPassword}
                required
              />

              <Button type="submit" loading={savingPassword}>
                Đổi mật khẩu
              </Button>
            </form>

            <div className="border-t border-border-subtle pt-4 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
              <div className="text-xs text-muted-foreground">
                Đăng xuất khỏi tất cả trình duyệt và thiết bị khác.
              </div>
              <Button variant="destructive" size="sm" onClick={handleLogoutAll}>
                Đăng xuất tất cả thiết bị
              </Button>
            </div>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
