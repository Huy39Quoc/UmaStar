"use client";

import { ApiError } from "@/api/client";
import { filesApi, validateUploadFile } from "@/api/files";
import { APP_CONFIG } from "@/lib/config";
import type { FileCategory, FileUploadResponse } from "@/types/api";

// Tệp đã tải trong phiên này, để không tải lại mỗi lần hiện.
const loaded = new Map<string, Promise<string>>();

export const fileService = {
  /** Máy chủ lưu cục bộ trả đường dẫn tương đối và đòi đăng nhập, nên không dùng thẳng làm liên kết được. */
  isPrivate: (path: string) => !/^(https?:|blob:|\/)/.test(path),
  /** Địa chỉ mở được của tệp riêng tư. */
  src(path: string): Promise<string> {
    let src = loaded.get(path);
    if (!src) {
      src = filesApi.load(path).then((blob) => URL.createObjectURL(blob));
      src.catch(() => loaded.delete(path));
      loaded.set(path, src);
    }
    return src;
  },
  async upload(
    file: File,
    category: FileCategory = "IMAGE",
  ): Promise<FileUploadResponse> {
    if (APP_CONFIG.useMock) {
      const validationError = validateUploadFile(file, category);
      if (validationError) {
        throw new ApiError({
          message: validationError,
          status: 400,
          code: 500,
        });
      }
      return {
        url: URL.createObjectURL(file),
        originalName: file.name,
        contentType: file.type || "application/octet-stream",
        size: file.size,
        category,
      };
    }

    return filesApi.upload(file, category);
  },
};
