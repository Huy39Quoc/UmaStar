package umastar.dto.response;

import umastar.enums.IncidentStatus;
import umastar.enums.IncidentType;
import umastar.enums.Severity;

import java.time.Instant;
import java.util.UUID;

/** Một sự cố của chuyến, kèm chuyến/đơn liên quan, ngựa (nếu có), người báo và kết quả xử lý. */
public record IncidentResponse(
        UUID id,
        UUID tripId,
        int tripSequenceNo,
        UUID orderId,
        String orderCode,
        UUID horseId,
        String horseName,
        IncidentType incidentType,
        Severity severity,
        IncidentStatus status,
        String description,
        String photoUrl,
        Double latitude,
        Double longitude,
        UUID reportedById,
        String reportedByName,
        Instant reportedAt,
        UUID resolvedById,
        String resolvedByName,
        Instant resolvedAt,
        String resolutionNote) {
}
