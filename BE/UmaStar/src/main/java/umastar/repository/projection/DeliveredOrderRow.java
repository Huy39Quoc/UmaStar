package umastar.repository.projection;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Một đơn đã giao (DELIVERED / COMPLETED) cho báo cáo chi phí; {@code deliveredAt} là lần bàn giao muộn nhất của đơn. */
public record DeliveredOrderRow(
        UUID orderId,
        String orderCode,
        String currency,
        BigDecimal quotedPrice,
        BigDecimal actualCost,
        Instant deliveredAt) {
}
