package umastar.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Thứ tự mới của các điểm dừng ({@code PATCH /api/v1/trips/{id}/stops/reorder}): phải liệt kê đúng một lần mọi điểm dừng hiện có
 * của chuyến. Vì giờ đến dự kiến phải tăng dần theo thứ tự điểm dừng, đổi thứ tự thường kéo theo đổi giờ: mỗi phần tử có thể kèm
 * giờ đến / giờ rời mới (bỏ trống thì giữ nguyên giờ hiện tại).
 */
public record ReorderStopsRequest(

        @NotEmpty(message = "Vui lòng liệt kê các điểm dừng theo thứ tự mới")
        List<@NotNull(message = "Thông tin điểm dừng không được để trống") @Valid Item> stops) {

    /** Một điểm dừng ở vị trí mới, kèm giờ mới (tùy chọn). */
    public record Item(
            @NotNull(message = "Mã điểm dừng không được để trống") UUID stopId,
            Instant plannedArrival,
            Instant plannedDeparture) {
    }
}
