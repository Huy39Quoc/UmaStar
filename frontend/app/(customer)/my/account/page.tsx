"use client";

import { useState, type FormEvent } from "react";
import { useRouter } from "next/navigation";
import { ApiError } from "@/api/client";
import { Folio } from "@/components/customer/folio";
import { WorkHeader } from "@/components/customer/work-header";
import { Input } from "@/components/ui/input";
import { LoadState } from "@/components/ui/load-state";
import { ConfirmDialog } from "@/components/ui/modal";
import { Select } from "@/components/ui/select";
import { useAsync } from "@/hooks";
import { BUTTON_DANGER, BUTTON_OUTLINE, BUTTON_PRIMARY, FIELD, SHEET } from "@/lib/customer-classes";
import { authService, customerService } from "@/services";
import { toast } from "@/stores/toast-store";

type Section = "club" | "person" | "password";

export default function CustomerAccountPage() {
  const router = useRouter();
  const { data, error, reload } = useAsync(async () => {
    const [club, person, countries] = await Promise.all([customerService.profile(), authService.getProfile(), customerService.countries()]);
    return { club, person, countries: [...countries.home, ...countries.partners] };
  }, "customer-account");
  const [saving, setSaving] = useState<Section | null>(null);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [leaving, setLeaving] = useState(false);

  /** Lưu một phần của trang; lỗi từng ô do máy chủ trả về hiện ngay dưới ô đó. */
  async function save(section: Section, event: FormEvent<HTMLFormElement>, action: (text: (name: string) => string) => Promise<unknown>, message: string) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setSaving(section);
    setErrors({});
    try {
      await action((name) => String(form.get(name) ?? ""));
      toast.success(message);
      if (section === "password") router.replace("/login");
    } catch (cause) {
      if (cause instanceof ApiError && cause.errors) setErrors(cause.errors);
      toast.error("Chưa lưu được", cause instanceof Error ? cause.message : undefined);
    } finally {
      setSaving(null);
    }
  }

  async function logout(everywhere: boolean) {
    try {
      await (everywhere ? authService.logoutAll() : authService.logout());
    } finally {
      router.replace("/login");
    }
  }

  return (
    <div className={`${SHEET} pb-12`}>
      <WorkHeader title="Tài khoản">
        <button type="button" onClick={() => void logout(false)} className={BUTTON_OUTLINE}>
          Đăng xuất
        </button>
      </WorkHeader>
      {!data && <LoadState error={error} onRetry={reload} />}
      {data && (
        <div className="border-t border-border">
          <Folio title={data.club.customerType === "CLUB" ? "Câu lạc bộ" : "Chủ ngựa"}>
            <form
              className="grid gap-4 sm:grid-cols-2"
              onSubmit={(event) =>
                void save(
                  "club",
                  event,
                  (text) =>
                    customerService.saveProfile({
                      organizationName: text("organizationName").trim(),
                      taxCode: text("taxCode").trim() || null,
                      address: text("address").trim() || null,
                      countryId: text("countryId") || null,
                    }),
                  "Đã lưu thông tin",
                )
              }
            >
              <Input name="organizationName" label={data.club.customerType === "CLUB" ? "Tên câu lạc bộ" : "Tên khách hàng"} required maxLength={200} className={FIELD} defaultValue={data.club.organizationName} error={errors.organizationName} />
              <Input name="taxCode" label="Mã số thuế" maxLength={50} className={FIELD} defaultValue={data.club.taxCode ?? ""} error={errors.taxCode} />
              <Select
                name="countryId"
                label="Quốc gia"
                className={FIELD}
                defaultValue={data.club.country?.id ?? ""}
                options={[
                  { value: "", label: "Chưa chọn" },
                  // Nước đã lưu có thể không còn trong danh sách; vẫn giữ để khỏi mất khi lưu.
                  ...[...data.countries, ...(data.club.country && !data.countries.some((item) => item.id === data.club.country?.id) ? [data.club.country] : [])].map((item) => ({
                    value: item.id,
                    label: item.nameVi || item.name,
                  })),
                ]}
                error={errors.countryId}
              />
              <Input name="address" label="Địa chỉ" maxLength={500} className={FIELD} defaultValue={data.club.address ?? ""} error={errors.address} />
              <div className="sm:col-span-2">
                <button type="submit" disabled={saving !== null} className={BUTTON_PRIMARY}>
                  {saving === "club" ? "Đang lưu..." : "Lưu thông tin"}
                </button>
              </div>
            </form>
          </Folio>

          <Folio title="Người liên hệ" aside={<p>Đăng nhập bằng {data.person.email}.</p>}>
            <form
              className="grid gap-4 sm:grid-cols-2"
              onSubmit={(event) => void save("person", event, (text) => authService.updateProfile({ fullName: text("fullName").trim(), phone: text("phone").trim() || null }), "Đã lưu người liên hệ")}
            >
              <Input name="fullName" label="Họ và tên" required maxLength={150} autoComplete="name" className={FIELD} defaultValue={data.person.fullName} error={errors.fullName} />
              <Input name="phone" type="tel" label="Số điện thoại" autoComplete="tel" className={FIELD} defaultValue={data.person.phone ?? ""} error={errors.phone} />
              <div className="sm:col-span-2">
                <button type="submit" disabled={saving !== null} className={BUTTON_PRIMARY}>
                  {saving === "person" ? "Đang lưu..." : "Lưu người liên hệ"}
                </button>
              </div>
            </form>
          </Folio>

          <Folio title="Mật khẩu" aside={<p>Đổi xong bạn sẽ đăng nhập lại.</p>}>
            <form
              className="grid gap-4 sm:grid-cols-2"
              // Không cắt khoảng trắng của mật khẩu.
              onSubmit={(event) => void save("password", event, (text) => authService.changePassword({ currentPassword: text("currentPassword"), newPassword: text("newPassword") }), "Đã đổi mật khẩu")}
            >
              <Input name="currentPassword" type="password" label="Mật khẩu hiện tại" required autoComplete="current-password" className={FIELD} error={errors.currentPassword} />
              <Input name="newPassword" type="password" label="Mật khẩu mới" required minLength={8} autoComplete="new-password" hint="Ít nhất 8 ký tự, có chữ hoa, chữ thường và chữ số" className={FIELD} error={errors.newPassword} />
              <div className="flex flex-wrap items-center gap-6 sm:col-span-2">
                <button type="submit" disabled={saving !== null} className={BUTTON_PRIMARY}>
                  {saving === "password" ? "Đang đổi..." : "Đổi mật khẩu"}
                </button>
                <button type="button" onClick={() => setLeaving(true)} className={BUTTON_DANGER}>
                  Đăng xuất mọi thiết bị
                </button>
              </div>
            </form>
          </Folio>
        </div>
      )}
      {leaving && (
        <ConfirmDialog
          open
          title="Đăng xuất mọi thiết bị?"
          description="Bạn sẽ phải đăng nhập lại trên từng thiết bị, kể cả máy này."
          confirmLabel="Đăng xuất mọi thiết bị"
          onClose={() => setLeaving(false)}
          onConfirm={() => logout(true)}
        />
      )}
    </div>
  );
}
