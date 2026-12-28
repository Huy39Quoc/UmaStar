"use client";

import { ApiError, apiRequest } from "@/api/client";
import type { FileCategory, FileUploadResponse } from "@/types/api";

const FILE_RULES: Record<
  FileCategory,
  { maxBytes: number; maxMb: number; mimeTypes: string[]; label: string }
> = {
  IMAGE: {
    maxBytes: 5 * 1024 * 1024,
    maxMb: 5,
    mimeTypes: ["image/jpeg", "image/png"],
    label: "JPG, PNG",
  },
  DOCUMENT: {
    maxBytes: 10 * 1024 * 1024,
    maxMb: 10,
    mimeTypes: ["application/pdf", "image/jpeg", "image/png"],
    label: "PDF, JPG, PNG",
  },
  SIGNATURE: {
    maxBytes: 2 * 1024 * 1024,
    maxMb: 2,
    mimeTypes: ["image/jpeg", "image/png"],
    label: "JPG, PNG",
  },
};

export function validateUploadFile(
  file: File,
  category: FileCategory,
): string | null {
  const rule = FILE_RULES[category];
  if (file.size === 0) {
    return "Tệp tải lên không được rỗng.";
  }
  if (file.size > rule.maxBytes) {
    return `Dung lượng tối đa cho ${category} là ${rule.maxMb} MB.`;
  }
  if (file.type && !rule.mimeTypes.includes(file.type)) {
    return `Định dạng không hợp lệ. Chỉ chấp nhận: ${rule.label}.`;
  }
  return null;
}

export const filesApi = {
  load: (path: string) => apiRequest<Blob>(`/files/${path}`, { asBlob: true, headers: { Accept: "*/*" } }),
  upload(
    file: File,
    category: FileCategory = "IMAGE",
  ): Promise<FileUploadResponse> {
    const validationError = validateUploadFile(file, category);
    if (validationError) {
      throw new ApiError({
        message: validationError,
        status: 400,
        code: 500,
      });
    }

    const formData = new FormData();
    formData.append("file", file);

    return apiRequest<FileUploadResponse>(
      `/files/upload?category=${encodeURIComponent(category)}`,
      {
        method: "POST",
        body: formData,
      },
    );
  },
};
