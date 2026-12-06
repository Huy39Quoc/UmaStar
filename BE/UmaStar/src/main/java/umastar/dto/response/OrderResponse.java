package umastar.dto.response;

import umastar.enums.OrderStatus;
import umastar.enums.TransportType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Chi tiết đầy đủ của một đơn vận chuyển (gồm danh sách ngựa và ảnh minh chứng). Các trường báo giá, duyệt, từ chối, hủy và
 * người phụ trách ({@code specialist}, {@code coordinator}, {@code assignedAt}) là null cho tới khi đơn đi qua bước tương ứng.
 */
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
        UserSummaryResponse specialist,
        UserSummaryResponse coordinator,
        Instant assignedAt,
        List<OrderHorseResponse> horses,
        Instant createdAt,
        Instant updatedAt) {
}

