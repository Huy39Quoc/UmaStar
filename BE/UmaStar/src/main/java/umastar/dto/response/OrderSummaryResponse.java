package umastar.dto.response;

import umastar.enums.OrderStatus;
import umastar.enums.TransportType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Một dòng trong danh sách đơn: thông tin chính để duyệt nhanh; ngựa và ảnh chỉ có ở chi tiết đơn. */
public record OrderSummaryResponse(
        UUID id,
        String orderCode,
        UUID customerId,
        String customerName,
        TransportType transportType,
        OrderStatus status,
        OrderPlaceResponse origin,
        OrderPlaceResponse destination,
        Instant requestedDeparture,
        Instant requestedArrival,
        int horseCount,
        BigDecimal quotedPrice,
        String currency,
        Instant createdAt) {
}
