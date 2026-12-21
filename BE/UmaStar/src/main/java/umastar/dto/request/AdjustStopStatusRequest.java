package umastar.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import umastar.enums.StopStatus;
import umastar.util.InputNormalizer;

import java.time.Instant;

/**
 * Coordinator điều chỉnh trạng thái một điểm dừng ({@code PATCH /api/v1/trips/{id}/stops/{stopId}/status}). Bắt buộc có lý do để
 * truy vết. {@code occurredAt} là giờ sự việc thực sự xảy ra (bỏ trống nghĩa là bây giờ); chỉ dùng làm giờ đến khi chuyển sang ARRIVED.
 */
public record AdjustStopStatusRequest(

        @NotNull(message = "Vui lòng chọn trạng thái mới của điểm dừng")
        StopStatus status,

        @NotBlank(message = "Vui lòng nhập lý do điều chỉnh")
        @Size(max = 1000, message = "Lý do tối đa 1000 ký tự")
        String reason,

        Instant occurredAt) {

    public AdjustStopStatusRequest {
        reason = InputNormalizer.blankToNull(reason);
    }
}
