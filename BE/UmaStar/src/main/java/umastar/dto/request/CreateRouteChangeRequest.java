package umastar.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import umastar.util.InputNormalizer;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Đề xuất đổi lộ trình từ một sự cố ({@code POST /api/v1/incidents/{id}/route-change}). {@code extraCost} bỏ trống nghĩa là không
 * phát sinh chi phí (0); {@code newEta} phải ở tương lai.
 */
public record CreateRouteChangeRequest(

        @NotBlank(message = "Vui lòng nhập lý do đổi lộ trình")
        @Size(max = 2000, message = "Lý do tối đa 2000 ký tự")
        String reason,

        @NotBlank(message = "Vui lòng mô tả lộ trình mới")
        @Size(max = 2000, message = "Mô tả lộ trình mới tối đa 2000 ký tự")
        String newRouteSummary,

        @DecimalMin(value = "0.0", message = "Chi phí phát sinh không được âm")
        @Digits(integer = 13, fraction = 2, message = "Chi phí phát sinh tối đa 13 chữ số nguyên và 2 chữ số thập phân")
        BigDecimal extraCost,

        @NotNull(message = "Vui lòng nhập thời gian dự kiến đến mới")
        Instant newEta) {

    public CreateRouteChangeRequest {
        reason = InputNormalizer.blankToNull(reason);
        newRouteSummary = InputNormalizer.blankToNull(newRouteSummary);
        extraCost = extraCost == null ? BigDecimal.ZERO : extraCost;
    }
}
