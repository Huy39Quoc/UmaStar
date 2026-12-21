export interface ErrorResponse {
  timestamp: string;
  status: number;
  code: number;
  error: string;
  message: string;
  path: string;
  errors?: Record<string, string>;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface MessageResponse {
  message: string;
}

export type FileCategory = "DOCUMENT" | "IMAGE" | "SIGNATURE";

export interface FileUploadResponse {
  url: string;
  originalName: string;
  contentType: string;
  size: number;
  category: FileCategory;
}
