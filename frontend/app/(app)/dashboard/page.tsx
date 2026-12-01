"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { ArrowRight, Compass, ShieldCheck, UserCheck } from "lucide-react";
import { authApi } from "@/lib/api/auth";
import {
  formatDateTime,
  ORDER_STATUS_META,
  ROLE_LABELS,
  USER_STATUS_META,
} from "@/lib/format";
import { useAuthStore } from "@/lib/stores/auth-store";
import type { UserProfile } from "@/types/domain";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { StatusBadge } from "@/components/ui/status-badge";
import { Skeleton } from "@/components/ui/loading";

export default function DashboardPage() {
  const user = useAuthStore((s) => s.user);
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [profileError, setProfileError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    authApi
      .getProfile()
      .then((data) => {
        if (active) setProfile(data);
      })
      .catch((err: unknown) => {
        if (active) {
          setProfileError(
            err instanceof Error ? err.message : "Không thể tải hồ sơ cá nhân",
          );
        }
      });
    return () => {
      active = false;
    };
  }, []);

  const currentRole = profile?.role ?? user?.role;
  const userStatusMeta = profile ? USER_STATUS_META[profile.status] : null;
  const transitSampleMeta = ORDER_STATUS_META.IN_TRANSIT;

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-[28px] font-semibold leading-tight tracking-tight text-foreground">
            Bảng điều hành UmaStar
          </h1>
          <p className="mt-1 text-sm text-muted-foreground">
            Xin chào{" "}
            <span className="font-medium text-foreground">
              {profile?.fullName ?? user?.fullName ?? "bạn"}
            </span>
            {currentRole ? ` · ${ROLE_LABELS[currentRole]}` : ""}
          </p>
        </div>

        {userStatusMeta && (
          <StatusBadge
            label={userStatusMeta.label}
            tone={userStatusMeta.tone}
            code={userStatusMeta.code}
            showCode
          />
        )}
      </div>

      {/* Live Journey Corridor Surface (dark per docs/v3/README.md Rule #1) */}
      <Card variant="journey">
        <CardHeader className="border-b border-journey-border pb-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2.5">
              <Compass className="h-4 w-4 text-accent" aria-hidden="true" />
              <span className="text-xs font-medium uppercase tracking-[0.18em] text-accent">
                Hành lang vận chuyển
              </span>
            </div>
            <StatusBadge
              label={transitSampleMeta.label}
              tone={transitSampleMeta.tone}
              code={transitSampleMeta.code}
              showCode
            />
          </div>
          <CardTitle className="pt-2 text-journey-foreground">
            Khung điều hành vận chuyển ngựa đua xuyên quốc gia
          </CardTitle>
          <CardDescription className="text-journey-muted">
            Bề mặt tối chỉ dùng cho khu vực hành trình đang chạy (corridor /
            spotlight / live rail). Khi Backend hoàn tất P4–P7, dữ liệu chuyến
            thực tế sẽ hiển thị tại đây.
          </CardDescription>
        </CardHeader>
        <CardContent className="pt-4">
          <div className="flex flex-wrap items-center justify-between gap-4 text-xs text-journey-muted">
            <span>
              Base frontend đã sẵn sàng với Next.js 16.4.6 · Zustand JWT
              Rotation · DESIGN.md v3 tokens
            </span>
            <Link
              href="/profile"
              className="inline-flex items-center gap-1.5 font-medium text-accent hover:underline"
            >
              <span>Kiểm tra hồ sơ & đổi mật khẩu</span>
              <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
            </Link>
          </div>
        </CardContent>
      </Card>

      <div className="grid gap-5 md:grid-cols-2">
        <Card>
          <CardHeader>
            <div className="flex items-center gap-2 text-muted-foreground">
              <UserCheck className="h-4 w-4" aria-hidden="true" />
              <span className="text-xs font-medium uppercase tracking-wider">
                Phiên đăng nhập hiện tại (Live BE P0)
              </span>
            </div>
            <CardTitle>Thông tin tài khoản</CardTitle>
          </CardHeader>
          <CardContent className="space-y-3 text-sm">
            {profileError ? (
              <p className="text-[var(--status-danger-fg)]">{profileError}</p>
            ) : profile ? (
              <dl className="grid grid-cols-2 gap-y-2.5 text-sm">
                <dt className="text-muted-foreground">Email</dt>
                <dd className="font-medium text-right">{profile.email}</dd>
                <dt className="text-muted-foreground">Số điện thoại</dt>
                <dd className="font-mono text-right tabular-nums">
                  {profile.phone ?? "Chưa cập nhật"}
                </dd>
                <dt className="text-muted-foreground">Đăng nhập gần nhất</dt>
                <dd className="text-right tabular-nums">
                  {formatDateTime(profile.lastLoginAt)}
                </dd>
                <dt className="text-muted-foreground">Ngày tạo</dt>
                <dd className="text-right tabular-nums">
                  {formatDateTime(profile.createdAt)}
                </dd>
              </dl>
            ) : (
              <div className="space-y-2.5" aria-busy="true">
                <Skeleton variant="text" className="h-4 w-full" />
                <Skeleton variant="text" className="h-4 w-5/6" />
                <Skeleton variant="text" className="h-4 w-3/4" />
                <Skeleton variant="text" className="h-4 w-2/3" />
              </div>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <div className="flex items-center gap-2 text-muted-foreground">
              <ShieldCheck className="h-4 w-4" aria-hidden="true" />
              <span className="text-xs font-medium uppercase tracking-wider">
                Lộ trình tích hợp Backend
              </span>
            </div>
            <CardTitle>Các module đã sẵn sàng nối API</CardTitle>
          </CardHeader>
          <CardContent className="space-y-2.5 text-sm text-muted-foreground">
            <p>
              • <strong className="text-foreground">P0 (Đã xong ở BE):</strong>{" "}
              Auth JWT + Refresh Rotation, Hồ sơ cá nhân, Quản lý nhân viên,
              Upload file.
            </p>
            <p>
              • <strong className="text-foreground">P1 (Đã xong ở BE):</strong>{" "}
              Quốc gia, Thành phố, Phương tiện (`vehicles`), Quy định kiểm dịch
              (`regulations`).
            </p>
            <p>
              • <strong className="text-foreground">P2–P10 (Tiếp theo):</strong>{" "}
              Ngựa đua, Đơn vận chuyển, Hồ sơ pháp lý, Lộ trình, Sự cố & Bàn
              giao.
            </p>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
