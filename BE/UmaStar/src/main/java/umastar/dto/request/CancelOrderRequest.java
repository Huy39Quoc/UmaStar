package umastar.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import umastar.util.InputNormalizer;

/** Yêu cầu hủy đơn vận chuyển ({@code POST /api/v1/orders/{id}/cancel}); lý do là bắt buộc. */
public record CancelOrderRequest(

        @NotBlank(message = "Vui lòng nhập lý do hủy đơn")
        @Size(max = 1000, message = "Lý do hủy tối đa 1000 ký tự")
        String reason) {

    public CancelOrderRequest {
        reason = InputNormalizer.trim(reason);
    }
}
