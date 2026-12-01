"use client";

import { ApiError } from "@/api/client";
import { filesApi, validateUploadFile } from "@/api/files";
import { APP_CONFIG } from "@/lib/config";
import type { FileCategory, FileUploadResponse } from "@/types/api";

export const fileService = {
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
