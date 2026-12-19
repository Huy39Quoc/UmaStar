package umastar.dto.response;

import umastar.enums.TripStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Toàn cảnh theo dõi một chuyến: vị trí GPS cuối, điểm dừng, nhật ký mốc, hành trình đã đi, cảnh báo đang mở và tóm tắt sức khỏe
 * ngựa (bản ghi mới nhất của từng con). {@code path} theo thứ tự thời gian tăng dần; {@code pathTruncated = true} nghĩa là chuyến
 * có nhiều điểm hơn mức trả về nên chỉ gồm các điểm mới nhất.
 */
public record TripTrackingResponse(
        UUID tripId,
        UUID orderId,
        String orderCode,
        int sequenceNo,
        TripStatus status,
        String vehicleCodeOrPlate,
        Instant plannedStart,
        Instant plannedEnd,
        Instant actualStart,
        Instant actualEnd,
        Double currentLat,
        Double currentLng,
        Instant lastLocationAt,
        List<TripStopResponse> stops,
        List<TripStatusLogResponse> statusLogs,
        List<TrackingPointResponse> path,
        boolean pathTruncated,
        List<TrackingIncidentResponse> openIncidents,
        List<HorseConditionResponse> latestHorseConditions) {
}
