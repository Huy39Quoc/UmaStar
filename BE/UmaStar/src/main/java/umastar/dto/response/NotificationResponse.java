package umastar.dto.response;

import umastar.enums.NotificationType;

import java.time.Instant;
import java.util.UUID;

/** Một thông báo của người dùng đang đăng nhập; {@code orderId} / {@code tripId} là {@code null} khi không gắn với đơn hay chuyến. */
public record NotificationResponse(
        UUID id,
        NotificationType type,
        String title,
        String message,
        UUID orderId,
        UUID tripId,
        boolean read,
        Instant readAt,
        Instant createdAt) {
}
