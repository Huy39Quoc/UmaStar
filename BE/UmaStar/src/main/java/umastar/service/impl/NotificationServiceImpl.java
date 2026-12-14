package umastar.service.impl;

import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.response.MarkAllReadResponse;
import umastar.dto.response.NotificationResponse;
import umastar.dto.response.PageResponse;
import umastar.entity.Notification;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.User;
import umastar.enums.NotificationType;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.NotificationMapper;
import umastar.repository.NotificationRepository;
import umastar.service.NotificationService;
import umastar.util.PageableFactory;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class NotificationServiceImpl implements NotificationService {

    static final int MAX_TITLE_LENGTH = 200;

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;
    private final EntityManager entityManager;

    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   NotificationMapper notificationMapper,
                                   EntityManager entityManager) {
        this.notificationRepository = notificationRepository;
        this.notificationMapper = notificationMapper;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public void notify(UUID userId, NotificationType type, String title, String message) {
        notify(userId, type, title, message, null, null);
    }

    @Override
    @Transactional
    public void notify(UUID userId, NotificationType type, String title, String message, UUID orderId, UUID tripId) {
        notificationRepository.save(buildNotification(userId, type, title, message, orderId, tripId));
    }

    @Override
    @Transactional
    public void notifyUsers(Collection<UUID> userIds, NotificationType type, String title, String message,
                            UUID orderId, UUID tripId) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        Set<UUID> recipients = new LinkedHashSet<>();
        for (UUID userId : userIds) {
            if (userId != null) {
                recipients.add(userId);
            }
        }
        if (recipients.isEmpty()) {
            return;
        }
        notificationRepository.saveAll(recipients.stream()
                .map(userId -> buildNotification(userId, type, title, message, orderId, tripId))
                .toList());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsSince(UUID orderId, NotificationType type, String titlePrefix, Instant since) {
        return notificationRepository.existsByOrderIdAndTypeAndTitleStartingWithAndCreatedAtAfter(orderId, type, titlePrefix, since);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> getMyNotifications(UUID userId, boolean unreadOnly,
                                                                 Integer page, Integer size) {
        Pageable pageable = PageableFactory.of(page, size, null, Set.of(),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<Notification> result = unreadOnly
                ? notificationRepository.findByUserIdAndReadFalse(userId, pageable)
                : notificationRepository.findByUserId(userId, pageable);
        return PageResponse.from(result, notificationMapper::toNotificationResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public long countMyUnread(UUID userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Override
    @Transactional
    public NotificationResponse markAsRead(UUID userId, UUID notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new AppException(ErrorCode.NOTIFICATION_NOT_FOUND));
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notification = notificationRepository.saveAndFlush(notification);
        }
        return notificationMapper.toNotificationResponse(notification);
    }

    @Override
    @Transactional
    public MarkAllReadResponse markAllAsRead(UUID userId) {
        return new MarkAllReadResponse(notificationRepository.markAllRead(userId, Instant.now()));
    }

    /** Dùng tham chiếu (không truy vấn DB) cho người nhận, đơn và chuyến; id sai sẽ bị khóa ngoại chặn khi ghi. */
    private Notification buildNotification(UUID userId, NotificationType type, String title, String message,
                                           UUID orderId, UUID tripId) {
        Objects.requireNonNull(userId, "userId là bắt buộc");
        Objects.requireNonNull(type, "type là bắt buộc");
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Tiêu đề thông báo là bắt buộc");
        }
        String cleanTitle = title.strip();
        if (cleanTitle.length() > MAX_TITLE_LENGTH) {
            cleanTitle = cleanTitle.substring(0, MAX_TITLE_LENGTH - 1) + "…";
        }

        Notification notification = new Notification();
        notification.setUser(entityManager.getReference(User.class, userId));
        notification.setType(type);
        notification.setTitle(cleanTitle);
        notification.setMessage(message == null || message.isBlank() ? null : message.strip());
        if (orderId != null) {
            notification.setOrder(entityManager.getReference(TransportOrder.class, orderId));
        }
        if (tripId != null) {
            notification.setTrip(entityManager.getReference(Trip.class, tripId));
        }
        return notification;
    }
}
