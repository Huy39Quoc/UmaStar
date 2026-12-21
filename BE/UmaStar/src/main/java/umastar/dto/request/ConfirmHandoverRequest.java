package umastar.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import umastar.util.InputNormalizer;

/** Khách hàng xác nhận biên bản bàn giao ({@code POST /api/v1/handovers/{id}/confirm}); đánh giá {@code rating} 1–5 và {@code feedback} đều tùy chọn. */
public record ConfirmHandoverRequest(

        @Min(value = 1, message = "Đánh giá từ 1 đến 5 sao")
        @Max(value = 5, message = "Đánh giá từ 1 đến 5 sao")
        Integer rating,

        @Size(max = 2000, message = "Nhận xét tối đa 2000 ký tự")
        String feedback) {

    public ConfirmHandoverRequest {
        feedback = InputNormalizer.blankToNull(feedback);
    }
}
