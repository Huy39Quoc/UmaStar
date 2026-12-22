package umastar.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** Chốt chi phí thực tế của đơn ({@code PATCH /api/v1/orders/{id}/final-cost}), cùng đơn vị tiền tệ với đơn. */
public record UpdateFinalCostRequest(

        @NotNull(message = "Vui lòng nhập chi phí thực tế")
        @DecimalMin(value = "0.0", message = "Chi phí thực tế không được âm")
        @Digits(integer = 13, fraction = 2, message = "Chi phí thực tế tối đa 13 chữ số nguyên và 2 chữ số thập phân")
        BigDecimal actualCost) {
}
