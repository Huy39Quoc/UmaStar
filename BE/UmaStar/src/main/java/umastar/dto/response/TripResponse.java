package umastar.dto.response;

import umastar.enums.TripStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Một chuyến của đơn vận chuyển. Các trường thực tế ({@code actualStart}, {@code actualEnd}), xác nhận và hủy là null cho tới khi
 * chuyến đi qua bước tương ứng.
 */
public record TripResponse(
        UUID id,
        UUID orderId,
        String orderCode,
        int sequenceNo,
        TripVehicleResponse vehicle,
        String flightNumber,
        Instant plannedStart,
        Instant plannedEnd,
        Instant actualStart,
        Instant actualEnd,
        TripStatus status,
        boolean confirmed,
        Instant confirmedAt,
        String cancelReason,
        Instant cancelledAt,
        String plannedByName,
        Instant createdAt,
        Instant updatedAt) {
}
