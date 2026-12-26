"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { Modal } from "@/components/ui/modal";
import type { UserDialogProps } from "@/interfaces/user";
import { FIELD, LABEL } from "@/lib/figma-classes";
import { ROLE_LABELS } from "@/lib/format";
import { managerService } from "@/services";
import { toast } from "@/stores/toast-store";
import type { Role } from "@/types/domain";

// Khách hàng tự đăng ký; Manager chỉ tạo tài khoản nhân viên.
const STAFF_ROLES: Role[] = ["TRANSPORT_SPECIALIST", "FLEET_COORDINATOR", "DRIVER", "ESCORT", "LOGISTICS_MANAGER"];

/** Tạo tài khoản nhân viên. Chỉ render khi cần để lần mở nào cũng bắt đầu trống. */
export function UserDialog({ onClose, onSaved }: UserDialogProps) {
  const [form, setForm] = useState({ fullName: "", email: "", phone: "", password: "", role: STAFF_ROLES[0] });
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    try {
      await managerService.createUser({ ...form, phone: form.phone.trim() || undefined });
      toast.success("Đã tạo tài khoản");
      onSaved();
    } catch (cause) {
      toast.error("Không tạo được tài khoản", cause instanceof Error ? cause.message : undefined);
      setBusy(false);
    }
  }

  return (
    <Modal open onClose={onClose} title="Tạo tài khoản nhân viên">
      <form className="space-y-3" onSubmit={(event) => void submit(event)}>
        <div className="grid gap-3 sm:grid-cols-2">
          <label className={LABEL}>
            Họ và tên *
            <input required maxLength={120} className={FIELD} value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
          </label>
          <label className={LABEL}>
            Số điện thoại
            <input type="tel" className={FIELD} value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
          </label>
          <label className={LABEL}>
            Email công việc *
            <input required type="email" className={FIELD} value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
          </label>
          <label className={LABEL}>
            Vai trò *
            <select className={FIELD} value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value as Role })}>
              {STAFF_ROLES.map((role) => (
                <option key={role} value={role}>
                  {ROLE_LABELS[role]}
                </option>
              ))}
            </select>
          </label>
        </div>
        <label className={LABEL}>
          Mật khẩu khởi tạo *
          <input
            required
            type="password"
            autoComplete="new-password"
            minLength={8}
            maxLength={72}
            pattern="(?=.*[a-z])(?=.*[A-Z])(?=.*\d).+"
            title="Từ 8 ký tự, có chữ hoa, chữ thường và chữ số"
            placeholder="Từ 8 ký tự, có chữ hoa, chữ thường, chữ số"
            className={FIELD}
            value={form.password}
            onChange={(e) => setForm({ ...form, password: e.target.value })}
          />
        </label>
        <div className="flex justify-end gap-2.5">
          <Button type="button" variant="outline" onClick={onClose}>
            Đóng
          </Button>
          <Button type="submit" loading={busy}>
            Tạo tài khoản
          </Button>
        </div>
      </form>
    </Modal>
  );
}
