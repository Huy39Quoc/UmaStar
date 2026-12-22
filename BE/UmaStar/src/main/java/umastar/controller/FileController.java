package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import umastar.dto.response.FileUploadResponse;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.service.FileStorageService;
import umastar.storage.AllowedFileType;
import umastar.storage.FileCategory;
import umastar.storage.StoredFile;

import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/** API tải ảnh và tài liệu lên hệ thống lưu trữ (Cloudinary hoặc Local). Mọi người dùng đã đăng nhập đều dùng được. */
@RestController
@RequestMapping("/api/v1/files")
@Tag(name = "Files", description = "Tải ảnh & tài liệu lên hệ thống — [Mọi role đã đăng nhập]")
public class FileController {

    private static final Pattern YEAR_PATTERN = Pattern.compile("^\\d{4}$");
    private static final Pattern MONTH_PATTERN = Pattern.compile("^(0[1-9]|1[0-2])$");
    private static final Pattern STORED_FILENAME_PATTERN = Pattern.compile(
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\.(jpg|jpeg|png|pdf)$");

    private final FileStorageService fileStorageService;

    public FileController(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    /**
     * Tải lên 1 tệp theo phân loại {@code category}:
     * <ul>
     *   <li>{@code IMAGE} (mặc định): JPG/PNG tối đa 5 MB — ảnh ngựa trước vận chuyển, nhật ký sức khỏe, sự cố, bàn giao.</li>
     *   <li>{@code DOCUMENT}: PDF/JPG/PNG tối đa 10 MB — giấy tờ pháp lý / kiểm dịch.</li>
     *   <li>{@code SIGNATURE}: JPG/PNG tối đa 2 MB — ảnh chữ ký bàn giao.</li>
     * </ul>
     */
    @Operation(summary = "[Mọi role đã đăng nhập] Tải ảnh hoặc tài liệu lên",
            description = "Quyền truy cập: Đã đăng nhập (mọi role). Kiểm tra định dạng bằng magic bytes và giới hạn dung lượng theo category; trả về URL để gắn vào đơn/hồ sơ/nhật ký.")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FileUploadResponse uploadFile(
            @Parameter(description = "Tệp cần tải lên", required = true)
            @RequestPart("file") MultipartFile file,
            @Parameter(description = "Phân loại nghiệp vụ (mặc định IMAGE): IMAGE | DOCUMENT | SIGNATURE")
            @RequestParam(value = "category", defaultValue = "IMAGE") FileCategory category) {
        StoredFile stored = fileStorageService.store(file, category);
        return new FileUploadResponse(
                stored.path(),
                stored.originalName(),
                stored.contentType(),
                stored.size(),
                category
        );
    }

    /**
     * Xem / tải tệp đã lưu cục bộ ({@code STORAGE_PROVIDER=local}) theo đường dẫn tương đối do API upload trả về
     * (ví dụ {@code GET /api/v1/files/images/2026/12/{uuid}.png}). Khi dùng Cloudinary, tệp được mở trực tiếp qua URL CDN.
     */
    @Operation(summary = "[Mọi role đã đăng nhập] Xem / tải tệp đã lưu cục bộ",
            description = "Quyền truy cập: Đã đăng nhập (mọi role). Phục vụ ảnh/tài liệu đã tải lên khi hệ thống chạy chế độ lưu local.")
    @GetMapping("/{directory}/{year}/{month}/{filename}")
    public ResponseEntity<Resource> loadLocalFile(
            @PathVariable String directory,
            @PathVariable String year,
            @PathVariable String month,
            @PathVariable String filename) {
        FileCategory category = Arrays.stream(FileCategory.values())
                .filter(c -> c.getDirectory().equals(directory))
                .findFirst()
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_FILE_NAME));
        if (!YEAR_PATTERN.matcher(year).matches()
                || !MONTH_PATTERN.matcher(month).matches()
                || !STORED_FILENAME_PATTERN.matcher(filename).matches()) {
            throw new AppException(ErrorCode.INVALID_FILE_NAME);
        }
        String ext = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        AllowedFileType fileType = AllowedFileType.fromExtension(ext)
                .filter(category::allows)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_FILE_NAME));

        String relativePath = directory + "/" + year + "/" + month + "/" + filename;
        Resource resource = fileStorageService.load(relativePath);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fileType.getMimeType()))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePrivate())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(filename).build().toString())
                .body(resource);
    }
}

