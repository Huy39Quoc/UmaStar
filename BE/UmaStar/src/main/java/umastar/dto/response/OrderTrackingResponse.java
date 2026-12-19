package umastar.dto.response;

import umastar.enums.OrderStatus;

import java.util.List;
import java.util.UUID;

/** Theo dõi cả đơn: trạng thái đơn và tình hình từng chuyến theo thứ tự chặng. */
public record OrderTrackingResponse(
        UUID orderId,
        String orderCode,
        OrderStatus status,
        List<TripTrackingResponse> trips) {
}
