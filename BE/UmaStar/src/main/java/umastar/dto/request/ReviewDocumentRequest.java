package umastar.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import umastar.enums.ReviewDecision;
import umastar.util.InputNormalizer;

/**
 * Yêu cầu cập nhật kết quả duyệt giấy tờ ({@code PATCH /api/v1/documents/{id}/review}). {@code rejectReason} bắt buộc khi
 * {@code decision = REJECTED} (kiểm tra ở service) và bị bỏ qua khi duyệt.
 */
public record ReviewDocumentRequest(

        @NotNull(message = "Vui lòng chọn kết quả duyệt (APPROVED hoặc REJECTED)")
        ReviewDecision decision,

        @Size(max = 1000, message = "Lý do từ chối tối đa 1000 ký tự")
        String rejectReason) {

    public ReviewDocumentRequest {
        rejectReason = InputNormalizer.blankToNull(rejectReason);
    }
}
