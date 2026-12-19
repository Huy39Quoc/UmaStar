package umastar.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import umastar.util.InputNormalizer;

import java.time.LocalDate;

/**
 * Các trường văn bản gửi kèm file khi tải giấy tờ lên ({@code POST /api/v1/documents/{id}/upload}, multipart/form-data; file ở phần
 * {@code file}). Ngày theo định dạng {@code yyyy-MM-dd}. Các quy tắc cần ngữ cảnh (ngày cấp không ở tương lai, hết hạn sau ngày cấp
 * và còn hạn tới ngày đến dự kiến, giấy tờ {@code OTHER} phải có mô tả) do service kiểm tra.
 */
public record UploadDocumentRequest(

        @NotBlank(message = "Vui lòng nhập số giấy tờ")
        @Size(max = 100, message = "Số giấy tờ tối đa 100 ký tự")
        String docNumber,

        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate issueDate,

        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate expiryDate,

        @Size(max = 150, message = "Mô tả loại giấy tờ tối đa 150 ký tự")
        String docTypeOther) {

    public UploadDocumentRequest {
        docNumber = InputNormalizer.trim(docNumber);
        docTypeOther = InputNormalizer.blankToNull(docTypeOther);
    }
}
