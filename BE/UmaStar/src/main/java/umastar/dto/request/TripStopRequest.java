package umastar.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import umastar.enums.StopType;
import umastar.util.InputNormalizer;

import java.time.Instant;
import java.util.UUID;

/**
 * Nội dung một điểm dừng ({@code POST /api/v1/trips/{id}/stops}; cũng là nội dung của {@code PUT .../stops/{stopId}}, thay thế toàn bộ).
 * {@code sequenceNo} (tùy chọn) chỉ dùng khi thêm: vị trí chèn từ 1 tới số điểm dừng hiện có + 1; không gửi thì ORIGIN vào đầu,
 * DESTINATION vào cuối, các loại khác vào cuối (hoặc ngay trước DESTINATION nếu đã có). Khi sửa, vị trí bị bỏ qua (dùng {@code reorder}).
 * Vĩ độ và kinh độ phải gửi cùng nhau. Các quy tắc liên quan tới cả chuyến (thứ tự, giờ đến tăng dần trong khoảng chuyến,
 * đầu ORIGIN / cuối DESTINATION) do service kiểm tra.
 */
public record TripStopRequest(

        @NotNull(message = "Vui lòng chọn loại điểm dừng")
        StopType stopType,

        @Size(max = 100, message = "Tên loại điểm dừng tối đa 100 ký tự")
        String customTypeName,

        @NotBlank(message = "Vui lòng nhập tên địa điểm")
        @Size(max = 255, message = "Tên địa điểm tối đa 255 ký tự")
        String locationName,

        UUID cityId,

        @DecimalMin(value = "-90.0", message = "Vĩ độ phải từ -90 đến 90")
        @DecimalMax(value = "90.0", message = "Vĩ độ phải từ -90 đến 90")
        Double latitude,

        @DecimalMin(value = "-180.0", message = "Kinh độ phải từ -180 đến 180")
        @DecimalMax(value = "180.0", message = "Kinh độ phải từ -180 đến 180")
        Double longitude,

        @NotNull(message = "Vui lòng nhập thời gian dự kiến đến điểm dừng")
        Instant plannedArrival,

        Instant plannedDeparture,

        @Min(value = 1, message = "Số thứ tự điểm dừng phải từ 1")
        Integer sequenceNo) {

    public TripStopRequest {
        customTypeName = InputNormalizer.blankToNull(customTypeName);
        locationName = InputNormalizer.trim(locationName);
    }
}
