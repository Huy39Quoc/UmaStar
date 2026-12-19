package umastar.dto.response;

import umastar.enums.IncidentStatus;
import umastar.enums.IncidentType;
import umastar.enums.Severity;

import java.time.Instant;
import java.util.UUID;

/** Sự cố / cảnh báo đang mở ({@code OPEN}, {@code HANDLING}) của chuyến, hiển thị trên màn hình theo dõi. */
public record TrackingIncidentResponse(
        UUID id,
        IncidentType incidentType,
        Severity severity,
        IncidentStatus status,
        String description,
        Double latitude,
        Double longitude,
        UUID horseId,
        String horseName,
        Instant reportedAt) {
}
