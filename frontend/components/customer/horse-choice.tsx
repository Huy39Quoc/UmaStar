"use client";

import { useState } from "react";
import { ImagePlus, Loader2, X } from "lucide-react";
import { Input } from "@/components/ui/input";
import { StoredPhoto } from "@/components/ui/stored-photo";
import type { HorseChoiceProps } from "@/interfaces/customer";
import { FIELD } from "@/lib/customer-classes";
import { cn } from "@/lib/utils";
import { fileService } from "@/services";
import { toast } from "@/stores/toast-store";

const MAX_PHOTOS = 5; // giới hạn của máy chủ cho mỗi con

/** Một con ngựa trong đơn: chọn thì mở phần ảnh hiện trạng và ghi chú. */
export function HorseChoice({ horse, value, conflict, onChange }: HorseChoiceProps) {
  const [uploading, setUploading] = useState(false);
  const photos = value?.preTransportPhotoUrls ?? [];

  async function add(files: File[]) {
    if (!value) return;
    if (photos.length + files.length > MAX_PHOTOS) toast.warning(`Mỗi con tối đa ${MAX_PHOTOS} ảnh`);
    setUploading(true);
    try {
      const uploaded = await Promise.all(files.slice(0, MAX_PHOTOS - photos.length).map((file) => fileService.upload(file, "IMAGE")));
      onChange({ ...value, preTransportPhotoUrls: [...photos, ...uploaded.map((item) => item.url)] });
    } catch (cause) {
      toast.error("Không tải được ảnh", cause instanceof Error ? cause.message : undefined);
    } finally {
      setUploading(false);
    }
  }

  return (
    <li className="py-5 first:pt-0">
      <label className={cn("flex min-h-[44px] items-center gap-4", conflict && !value ? "opacity-60" : "cursor-pointer")}>
        <input
          type="checkbox"
          className="h-6 w-6 shrink-0 accent-[var(--primary)]"
          checked={Boolean(value)}
          // Đang chọn mà đổi ngày thành trùng lịch thì vẫn phải bỏ chọn được.
          disabled={uploading || (Boolean(conflict) && !value)}
          onChange={(event) => onChange(event.target.checked ? { horseId: horse.id, preTransportNote: null, specialNote: null, preTransportPhotoUrls: [] } : undefined)}
        />
        <span>
          <span className="block text-lg font-semibold leading-snug">{horse.name}</span>
          <span className={cn("text-sm", conflict ? "text-[var(--status-danger-fg)]" : "text-muted-foreground")}>
            {conflict ? `Trùng ngày với chuyến tới ${conflict.destination.cityName}` : [horse.breed, horse.weightKg && `${horse.weightKg} kg`].filter(Boolean).join(", ")}
          </span>
        </span>
      </label>
      {value && (
        <div className="mt-4 space-y-4 sm:pl-10">
          <div>
            <p className="text-sm font-medium">
              Ảnh hiện trạng <span className="font-normal text-muted-foreground">({photos.length}/{MAX_PHOTOS}, JPG hoặc PNG, tối đa 5 MB)</span>
            </p>
            <ul className="mt-2 flex flex-wrap gap-3">
              {photos.map((url, index) => (
                <li key={url} className="relative">
                  <StoredPhoto url={url} label={`Ảnh ${index + 1} của ${horse.name}`} className="block h-24 w-24 rounded-[10px] bg-muted bg-cover bg-center" />
                  <button
                    type="button"
                    disabled={uploading}
                    aria-label={`Bỏ ảnh ${index + 1} của ${horse.name}`}
                    onClick={() => onChange({ ...value, preTransportPhotoUrls: photos.filter((item) => item !== url) })}
                    className="absolute -right-2 -top-2 grid h-8 w-8 cursor-pointer place-items-center rounded-full border border-border bg-card"
                  >
                    <X className="h-4 w-4" aria-hidden="true" />
                  </button>
                </li>
              ))}
              {photos.length < MAX_PHOTOS && (
                <li>
                  <label className="grid h-24 w-24 cursor-pointer place-items-center rounded-[10px] border border-dashed border-foreground/40 text-sm font-medium focus-within:ring-2 focus-within:ring-ring hover:border-foreground">
                    <span className="flex flex-col items-center gap-1">
                      {uploading ? <Loader2 className="h-5 w-5 animate-spin" aria-hidden="true" /> : <ImagePlus className="h-5 w-5" aria-hidden="true" />}
                      {uploading ? "Đang tải" : "Thêm ảnh"}
                    </span>
                    <input
                      type="file"
                      multiple
                      accept="image/jpeg,image/png"
                      disabled={uploading}
                      aria-label={`Thêm ảnh của ${horse.name}`}
                      className="sr-only"
                      onChange={(event) => {
                        const files = [...(event.target.files ?? [])];
                        event.target.value = "";
                        void add(files);
                      }}
                    />
                  </label>
                </li>
              )}
            </ul>
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <Input label="Tình trạng trước chuyến" className={FIELD} disabled={uploading} maxLength={2000} value={value.preTransportNote ?? ""} onChange={(event) => onChange({ ...value, preTransportNote: event.target.value || null })} />
            <Input label="Lưu ý chăm sóc riêng" className={FIELD} disabled={uploading} maxLength={2000} value={value.specialNote ?? ""} onChange={(event) => onChange({ ...value, specialNote: event.target.value || null })} />
          </div>
        </div>
      )}
    </li>
  );
}
