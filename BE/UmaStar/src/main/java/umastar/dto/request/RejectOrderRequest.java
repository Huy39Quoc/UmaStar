package umastar.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import umastar.util.InputNormalizer;

/** Yêu cầu từ chối đơn ({@code POST /api/v1/orders/{id}/reject}); lý do là bắt buộc để khách hàng biết vì sao. */
public record RejectOrderRequest(

        @NotBlank(message = "Vui lòng nhập lý do từ chối đơn")
        @Size(max = 1000, message = "Lý do từ chối tối đa 1000 ký tự")
        String reason) {

    public RejectOrderRequest {
        reason = InputNormalizer.trim(reason);
    }
}
