package umastar.dto.request;

import jakarta.validation.constraints.NotNull;
import umastar.enums.AssignmentRole;

import java.util.UUID;

/**
 * Yêu cầu phân công một người vào chuyến ({@code POST /api/v1/trips/{id}/assignments}). Vai trò phân công phải khớp với
 * vai trò tài khoản của người được chọn: {@code DRIVER} cần tài khoản {@code DRIVER}, {@code ESCORT} cần tài khoản {@code ESCORT}.
 */
public record CreateTripAssignmentRequest(

        @NotNull(message = "Vui lòng chọn người được phân công")
        UUID userId,

        @NotNull(message = "Vui lòng chọn vai trò phân công (DRIVER hoặc ESCORT)")
        AssignmentRole assignmentRole) {
}
