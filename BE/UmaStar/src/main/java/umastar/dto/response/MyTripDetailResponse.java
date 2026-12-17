package umastar.dto.response;

import umastar.enums.AssignmentRole;
import umastar.enums.TransportType;
import umastar.enums.TripStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Chi tiết một chuyến dành cho Tài xế / Escort được phân công: lịch trình, điểm dừng theo thứ tự, ngựa của đơn (kèm số chuồng)
 * và đồng đội. {@code cancelReason} chỉ có khi chuyến đã hủy. Danh sách ngựa là toàn bộ ngựa của đơn chứa chuyến.
 */
public record MyTripDetailResponse(
        UUID id,
        UUID orderId,
        String orderCode,
        TransportType transportType,
        int sequenceNo,
        TripStatus status,
        boolean confirmed,
        Instant confirmedAt,
        String flightNumber,
        Instant plannedStart,
        Instant plannedEnd,
        Instant actualStart,
        Instant actualEnd,
        String cancelReason,
        TripVehicleResponse vehicle,
        AssignmentRole myRole,
        List<TripStopResponse> stops,
        List<TripHorseResponse> horses,
        List<TripTeammateResponse> teammates) {
}
