package umastar.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.multipart.MultipartFile;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/**
 * Kiểm tra tệp tải lên dùng chung cho mọi backend lưu trữ (local và Cloudinary):
 * kiểm tra rỗng, giới hạn dung lượng theo {@link FileCategory}, tên file, đuôi, MIME và magic bytes.
 */
public final class FileValidator {

    private static final Logger log = LoggerFactory.getLogger(FileValidator.class);
    private static final int MAX_ORIGINAL_NAME_LENGTH = 255;

    private FileValidator() {
    }

    public static ValidatedFile validate(MultipartFile file, FileCategory category) {
        if (category == null) {
            throw new AppException(ErrorCode.INVALID_REQUEST, "Vui lòng chọn loại tệp tải lên");
        }
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.INVALID_REQUEST, "File tải lên không được rỗng");
        }
        if (file.getSize() > category.getMaxBytes()) {
            throw tooLarge(category);
        }

        String originalName = sanitizeOriginalName(file.getOriginalFilename());
        AllowedFileType type = AllowedFileType.fromExtension(extensionOf(originalName))
                .filter(category::allows)
                .orElseThrow(() -> unsupported(category));
        if (!type.acceptsDeclaredMime(file.getContentType())) {
            throw unsupported(category);
        }
        if (!type.matchesSignature(readHeader(file))) {
            throw new AppException(ErrorCode.UNSUPPORTED_FILE_TYPE,
                    "Nội dung file không đúng với định dạng " + type.getStoredExtension().toUpperCase(Locale.ROOT));
        }
        return new ValidatedFile(originalName, type, file.getSize());
    }

    public static AppException tooLarge(FileCategory category) {
        return new AppException(ErrorCode.FILE_TOO_LARGE,
                "File vượt quá dung lượng cho phép (tối đa " + category.getMaxMegabytes() + " MB)");
    }

    private static AppException unsupported(FileCategory category) {
        return new AppException(ErrorCode.UNSUPPORTED_FILE_TYPE,
                "Chỉ chấp nhận file định dạng: " + category.allowedExtensionsText());
    }

    private static String sanitizeOriginalName(String rawName) {
        String name = rawName == null ? "" : rawName.trim();
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
        if (name.isBlank() || name.length() > MAX_ORIGINAL_NAME_LENGTH
                || name.chars().anyMatch(c -> c < 32 || c == 127)) {
            throw new AppException(ErrorCode.INVALID_FILE_NAME);
        }
        return name;
    }

    private static String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static byte[] readHeader(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return in.readNBytes(AllowedFileType.SIGNATURE_BYTES);
        } catch (IOException e) {
            log.error("Khong the doc noi dung file tai len", e);
            throw new AppException(ErrorCode.FILE_STORAGE_ERROR);
        }
    }
}

