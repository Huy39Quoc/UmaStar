package umastar.dto.response;

import umastar.enums.StopStatus;
import umastar.enums.StopType;

import java.time.Instant;
import java.util.UUID;

/** Một điểm dừng của chuyến, theo thứ tự {@code sequenceNo} (liên tục từ 1). Các mốc thực tế là null cho tới khi chuyến chạy tới điểm dừng này. */
public record TripStopResponse(
        UUID id,
        int sequenceNo,
        StopType stopType,
        String customTypeName,
        String locationName,
        UUID cityId,
        String cityName,
        Double latitude,
        Double longitude,
        Instant plannedArrival,
        Instant plannedDeparture,
        Instant actualArrival,
        Instant actualDeparture,
        StopStatus status) {
}
