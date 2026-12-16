package umastar.dto.response;

import umastar.enums.AssignmentRole;

import java.time.Instant;
import java.util.UUID;

/** Một phân công Tài xế / Escort trên chuyến. {@code assignedByName} là null nếu không xác định được người phân công. */
public record TripAssignmentResponse(
        UUID id,
        UUID userId,
        String fullName,
        String phone,
        AssignmentRole assignmentRole,
        String assignedByName,
        Instant assignedAt) {
}
