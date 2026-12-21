package umastar.dto.response;

import java.time.Instant;

/** Một điểm trên hành trình đã đi của chuyến (dùng để vẽ đường đi trên bản đồ). */
public record TrackingPointResponse(
        double latitude,
        double longitude,
        Double speedKmh,
        Double heading,
        Instant recordedAt) {
}
