package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.response.NotificationResponse;
import umastar.entity.Notification;

/** Chuyển đổi Entity → DTO cho thông báo. */
@Component
public class NotificationMapper {

    public NotificationResponse toNotificationResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getOrder() == null ? null : notification.getOrder().getId(),
                notification.getTrip() == null ? null : notification.getTrip().getId(),
                notification.isRead(),
                notification.getReadAt(),
                notification.getCreatedAt()
        );
    }
}
