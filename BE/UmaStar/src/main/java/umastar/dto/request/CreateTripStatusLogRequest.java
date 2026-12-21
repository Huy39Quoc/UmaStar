package umastar.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import umastar.enums.TripLogStatus;
import umastar.util.InputNormalizer;

import java.time.Instant;
import java.util.UUID;

/**
 * Báo cáo một mốc lộ trình ({@code POST /api/v1/trips/{id}/status-logs}). Chỉ nhận {@code ARRIVED_STOP} (đã đến điểm dừng) và
 * {@code CUSTOMS_CLEARED} (đã thông quan tại điểm dừng hải quan); {@code DEPARTED} do API bắt đầu chuyến ghi, {@code DELIVERED} do
 * bàn giao ghi. {@code reportedAt} bỏ trống nghĩa là báo tại thời điểm hiện tại. Tọa độ tùy chọn nhưng phải đi cùng nhau.
 */
public record CreateTripStatusLogRequest(

        @NotNull(message = "Vui lòng chọn điểm dừng")
        UUID stopId,

        @NotNull(message = "Vui lòng chọn mốc lộ trình")
        TripLogStatus status,

        Instant reportedAt,

        @DecimalMin(value = "-90.0", message = "Vĩ độ phải từ -90 đến 90")
        @DecimalMax(value = "90.0", message = "Vĩ độ phải từ -90 đến 90")
        Double latitude,

        @DecimalMin(value = "-180.0", message = "Kinh độ phải từ -180 đến 180")
        @DecimalMax(value = "180.0", message = "Kinh độ phải từ -180 đến 180")
        Double longitude,

        @Size(max = 500, message = "Đường dẫn ảnh tối đa 500 ký tự")
        String photoUrl,

        @Size(max = 1000, message = "Ghi chú tối đa 1000 ký tự")
        String note) {

    public CreateTripStatusLogRequest {
        photoUrl = InputNormalizer.blankToNull(photoUrl);
        note = InputNormalizer.blankToNull(note);
    }
}
