package umastar.dto.response;

import umastar.enums.OrderStatus;

import java.math.BigDecimal;
import java.util.UUID;

/** Kết quả chốt chi phí thực tế của đơn, đặt cạnh giá báo ({@code quotedPrice}) để đối chiếu. */
public record FinalCostResponse(
        UUID orderId,
        String orderCode,
        OrderStatus status,
        BigDecimal quotedPrice,
        BigDecimal actualCost,
        String currency) {
}
