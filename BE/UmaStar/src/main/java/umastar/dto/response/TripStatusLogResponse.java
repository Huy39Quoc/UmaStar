package umastar.dto.response;

import umastar.enums.StopStatus;
import umastar.enums.StopType;
import umastar.enums.TripLogStatus;
import umastar.enums.TripStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Một mốc lộ trình đã ghi, kèm trạng thái mới của điểm dừng và của chuyến sau khi báo cáo ({@code manual=true} nghĩa là Coordinator
 * nhập thay người thực hiện).
 */
public record TripStatusLogResponse(
        UUID id,
        UUID tripId,
        UUID stopId,
        StopType stopType,
        String stopLocationName,
        TripLogStatus status,
        UUID reportedById,
        String reportedByName,
        Instant reportedAt,
        Double latitude,
        Double longitude,
        boolean manual,
        String photoUrl,
        String note,
        StopStatus stopStatus,
        TripStatus tripStatus) {
}
