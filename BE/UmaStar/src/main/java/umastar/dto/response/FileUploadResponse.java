package umastar.dto.response;

import umastar.storage.FileCategory;

/**
 * Kết quả tải tệp / ảnh lên thành công.
 * {@code url} là URL Cloudinary ({@code https://res.cloudinary.com/...}) hoặc đường dẫn lưu nội bộ để gắn vào đơn/hồ sơ/nhật ký.
 */
public record FileUploadResponse(
        String url,
        String originalName,
        String contentType,
        long size,
        FileCategory category) {
}

