package umastar.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import umastar.enums.IncidentStatus;
import umastar.util.InputNormalizer;

/**
 * Đổi trạng thái sự cố ({@code PATCH /api/v1/incidents/{id}/status}): {@code OPEN → HANDLING → RESOLVED}. Đóng sự cố
 * ({@code RESOLVED}) bắt buộc {@code resolutionNote}.
 */
public record UpdateIncidentStatusRequest(

        @NotNull(message = "Vui lòng chọn trạng thái mới")
        IncidentStatus status,

        @Size(max = 2000, message = "Ghi chú xử lý tối đa 2000 ký tự")
        String resolutionNote) {

    public UpdateIncidentStatusRequest {
        resolutionNote = InputNormalizer.blankToNull(resolutionNote);
    }
}
