package umastar.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import umastar.util.InputNormalizer;

/** Yêu cầu hủy chuyến ({@code POST /api/v1/trips/{id}/cancel}); lý do là bắt buộc. */
public record CancelTripRequest(

        @NotBlank(message = "Vui lòng nhập lý do hủy chuyến")
        @Size(max = 1000, message = "Lý do hủy tối đa 1000 ký tự")
        String reason) {

    public CancelTripRequest {
        reason = InputNormalizer.trim(reason);
    }
}
