package umastar.dto.response;

import umastar.enums.OrderStatus;

import java.time.Instant;
import java.util.UUID;

/** Biên bản bàn giao của một chuyến, kèm trạng thái xác nhận / đánh giá của khách và trạng thái đơn hiện tại. */
public record HandoverResponse(
        UUID id,
        UUID tripId,
        int tripSequenceNo,
        UUID orderId,
        String orderCode,
        OrderStatus orderStatus,
        String receiverName,
        String receiverPhone,
        String handoverLocation,
        String horseConditionOnArrival,
        String signatureUrl,
        String photoUrl,
        UUID handedOverById,
        String handedOverByName,
        Instant handedOverAt,
        boolean confirmedByCustomer,
        Instant confirmedAt,
        Short rating,
        String feedback) {
}
