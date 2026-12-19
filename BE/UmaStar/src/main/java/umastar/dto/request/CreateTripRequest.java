package umastar.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import umastar.util.InputNormalizer;

import java.time.Instant;
import java.util.UUID;

/**
 * Yêu cầu tạo chuyến cho một đơn ({@code POST /api/v1/orders/{orderId}/trips}); cũng là nội dung của {@code PUT /api/v1/trips/{id}}
 * (thay thế toàn bộ). {@code flightNumber} chỉ dành cho chặng đường không. Các quy tắc cần ngữ cảnh (xe sẵn sàng, đủ sức chứa,
 * không trùng lịch, thời gian không ở quá khứ, {@code plannedEnd > plannedStart}) do service kiểm tra.
 */
public record CreateTripRequest(

        @NotNull(message = "Vui lòng chọn phương tiện")
        UUID vehicleId,

        @Size(max = 50, message = "Số hiệu chuyến bay tối đa 50 ký tự")
        String flightNumber,

        @NotNull(message = "Vui lòng nhập thời gian dự kiến xuất phát")
        Instant plannedStart,

        @NotNull(message = "Vui lòng nhập thời gian dự kiến đến")
        Instant plannedEnd) {

    public CreateTripRequest {
        flightNumber = InputNormalizer.blankToNull(flightNumber);
    }
}
