package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import umastar.dto.response.FileUploadResponse;
import umastar.service.FileStorageService;
import umastar.storage.FileCategory;
import umastar.storage.StoredFile;

/** API tải ảnh và tài liệu lên hệ thống lưu trữ (Cloudinary hoặc Local). Mọi người dùng đã đăng nhập đều dùng được. */
@RestController
@RequestMapping("/api/v1/files")
@Tag(name = "Files", description = "Tải ảnh & tài liệu lên hệ thống — [Mọi role đã đăng nhập]")
public class FileController {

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
}

