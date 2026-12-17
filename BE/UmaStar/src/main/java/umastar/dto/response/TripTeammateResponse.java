package umastar.dto.response;

import umastar.enums.AssignmentRole;

import java.util.UUID;

/** Đồng đội cùng được phân công trên chuyến (để Tài xế / Escort liên lạc với nhau). */
public record TripTeammateResponse(UUID userId, String fullName, String phone, AssignmentRole assignmentRole) {
}
