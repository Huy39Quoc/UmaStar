package umastar.dto.response;

import umastar.enums.OrderStatus;
import umastar.enums.TransportType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Chi tiết đầy đủ của một đơn vận chuyển (gồm danh sách ngựa và ảnh minh chứng). */
public record OrderResponse(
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
        String specialRequirements,
        BigDecimal quotedPrice,
        String currency,
        String rejectReason,
        String cancelReason,
        Instant approvedAt,
        List<OrderHorseResponse> horses,
        Instant createdAt,
        Instant updatedAt) {
}

