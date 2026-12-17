package umastar.dto.response;

import umastar.enums.AssignmentRole;
import umastar.enums.TripStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Một chuyến trong danh sách "chuyến của tôi" của Tài xế / Escort. {@code myRole} là vai trò của chính người xem trên chuyến;
 * {@code confirmed=false} nghĩa là kế hoạch chưa được chốt và còn có thể đổi. {@code horseCount} là số ngựa của đơn chứa chuyến.
 */
public record MyTripSummaryResponse(
        UUID id,
        UUID orderId,
        String orderCode,
        int sequenceNo,
        TripStatus status,
        boolean confirmed,
        String flightNumber,
        Instant plannedStart,
        Instant plannedEnd,
        Instant actualStart,
        Instant actualEnd,
        TripVehicleResponse vehicle,
        AssignmentRole myRole,
        long horseCount) {
}
