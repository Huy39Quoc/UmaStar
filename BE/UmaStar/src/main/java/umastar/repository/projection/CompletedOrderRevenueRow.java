package umastar.repository.projection;

import umastar.enums.TransportType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Một đơn COMPLETED cho báo cáo doanh thu; {@code completedAt} là lần khách xác nhận bàn giao muộn nhất của đơn. */
public record CompletedOrderRevenueRow(
        UUID orderId,
        UUID customerId,
        String customerName,
        TransportType transportType,
        String currency,
        BigDecimal quotedPrice,
        Instant completedAt) {
}
