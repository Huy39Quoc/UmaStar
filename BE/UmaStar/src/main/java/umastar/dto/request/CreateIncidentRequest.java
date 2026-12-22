package umastar.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import umastar.enums.IncidentType;
import umastar.enums.Severity;
import umastar.util.InputNormalizer;

import java.util.UUID;

/**
 * Báo cáo sự cố trên chuyến ({@code POST /api/v1/trips/{id}/incidents}). Chỉ nhận các loại do người thực hiện báo
 * (không nhận {@code ROUTE_DEVIATION}, {@code UNEXPECTED_STOP} vì hệ thống tự phát hiện từ GPS); {@code HORSE_MEDICAL} bắt buộc
 * {@code horseId}. Tọa độ tùy chọn nhưng phải đi cùng nhau; bỏ trống thì lấy vị trí GPS cuối của chuyến (nếu có).
 */
public record CreateIncidentRequest(

        @NotNull(message = "Vui lòng chọn loại sự cố")
        IncidentType incidentType,

        @NotNull(message = "Vui lòng chọn mức độ nghiêm trọng")
        Severity severity,

        @NotBlank(message = "Vui lòng mô tả sự cố")
        @Size(min = 10, max = 2000, message = "Mô tả sự cố từ 10 đến 2000 ký tự")
        String description,

        UUID horseId,

        @DecimalMin(value = "-90.0", message = "Vĩ độ phải từ -90 đến 90")
        @DecimalMax(value = "90.0", message = "Vĩ độ phải từ -90 đến 90")
        Double latitude,

        @DecimalMin(value = "-180.0", message = "Kinh độ phải từ -180 đến 180")
        @DecimalMax(value = "180.0", message = "Kinh độ phải từ -180 đến 180")
        Double longitude,

        @Size(max = 500, message = "Đường dẫn ảnh tối đa 500 ký tự")
        String photoUrl) {

    public CreateIncidentRequest {
        description = InputNormalizer.blankToNull(description);
        photoUrl = InputNormalizer.blankToNull(photoUrl);
    }
}
