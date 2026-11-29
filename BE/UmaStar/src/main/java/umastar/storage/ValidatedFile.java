package umastar.storage;

/**
 * Kết quả kiểm tra hợp lệ của tệp tải lên trước khi lưu trữ.
 */
public record ValidatedFile(String originalName, AllowedFileType type, long size) {
}

