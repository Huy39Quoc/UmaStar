package umastar.service.impl;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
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

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private EntityManager entityManager;

    private NotificationServiceImpl service() {
        return new NotificationServiceImpl(notificationRepository, new NotificationMapper(), entityManager);
    }

    @Test
    void notifyTruncatesLongTitleNormalizesBlankMessageAndBindsReferences() {
        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();

        User userRef = new User();
        userRef.setId(userId);
        TransportOrder orderRef = new TransportOrder();
        orderRef.setId(orderId);
        Trip tripRef = new Trip();
        tripRef.setId(tripId);

        when(entityManager.getReference(User.class, userId)).thenReturn(userRef);
        when(entityManager.getReference(TransportOrder.class, orderId)).thenReturn(orderRef);
        when(entityManager.getReference(Trip.class, tripId)).thenReturn(tripRef);

        String longTitle = "A".repeat(215);
        service().notify(userId, NotificationType.ORDER_UPDATE, "  " + longTitle + "  ", "   ", orderId, tripId);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());

        Notification saved = captor.getValue();
        assertEquals(NotificationServiceImpl.MAX_TITLE_LENGTH, saved.getTitle().length());
        assertTrue(saved.getTitle().endsWith("…"));
        assertNull(saved.getMessage());
        assertEquals(userId, saved.getUser().getId());
        assertEquals(orderId, saved.getOrder().getId());
        assertEquals(tripId, saved.getTrip().getId());
    }

    @Test
    void notifyValidatesRequiredInputsAndNotifyUsersDeduplicatesRecipients() {
        UUID u1 = UUID.randomUUID();
        UUID u2 = UUID.randomUUID();

        assertThrows(NullPointerException.class,
                () -> service().notify(null, NotificationType.ORDER_UPDATE, "Tiêu đề", null));
        assertThrows(NullPointerException.class,
                () -> service().notify(u1, null, "Tiêu đề", null));
        assertThrows(IllegalArgumentException.class,
                () -> service().notify(u1, NotificationType.ORDER_UPDATE, "   ", null));

        service().notifyUsers(Arrays.asList(null, null), NotificationType.STATUS_UPDATE, "Ok", "msg", null, null);
        verifyNoInteractions(notificationRepository);

        User ref1 = new User();
        ref1.setId(u1);
        User ref2 = new User();
        ref2.setId(u2);
        when(entityManager.getReference(User.class, u1)).thenReturn(ref1);
        when(entityManager.getReference(User.class, u2)).thenReturn(ref2);

        service().notifyUsers(Arrays.asList(u1, null, u2, u1), NotificationType.INCIDENT_ALERT, "Sự cố", "Chi tiết",
                null, null);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Notification>> listCaptor = ArgumentCaptor.forClass(List.class);
        verify(notificationRepository).saveAll(listCaptor.capture());
        assertEquals(2, listCaptor.getValue().size());
        assertEquals(u1, listCaptor.getValue().get(0).getUser().getId());
        assertEquals(u2, listCaptor.getValue().get(1).getUser().getId());
    }

    @Test
    void getMyNotificationsFiltersUnreadAndSortsNewestFirst() {
        UUID userId = UUID.randomUUID();
        Notification n = new Notification();
        n.setId(UUID.randomUUID());
        n.setType(NotificationType.CLEARANCE_DONE);
        n.setTitle("Thông quan xong");

        when(notificationRepository.findByUserIdAndReadFalse(eq(userId), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(n)));
        when(notificationRepository.countByUserIdAndReadFalse(userId)).thenReturn(3L);

        PageResponse<NotificationResponse> res = service().getMyNotifications(userId, true, 0, 10);
        assertEquals(1, res.content().size());
        assertEquals("Thông quan xong", res.content().get(0).title());
        assertEquals(3L, service().countMyUnread(userId));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(notificationRepository).findByUserIdAndReadFalse(eq(userId), pageableCaptor.capture());
        assertEquals("createdAt: DESC,id: DESC", pageableCaptor.getValue().getSort().toString());
    }

    @Test
    void markAsReadAndMarkAllReadHandleOwnershipAndIdempotency() {
        UUID userId = UUID.randomUUID();
        UUID unreadId = UUID.randomUUID();
        UUID readId = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();

        Notification unread = new Notification();
        unread.setId(unreadId);
        unread.setType(NotificationType.ORDER_UPDATE);
        unread.setTitle("Đơn đã duyệt");
        unread.setRead(false);

        when(notificationRepository.findByIdAndUserId(unreadId, userId)).thenReturn(Optional.of(unread));
        when(notificationRepository.saveAndFlush(unread)).thenReturn(unread);

        NotificationResponse marked = service().markAsRead(userId, unreadId);
        assertTrue(marked.read());
        assertNotNull(marked.readAt());

        Instant firstReadAt = Instant.parse("2026-12-01T08:00:00Z");
        Notification alreadyRead = new Notification();
        alreadyRead.setId(readId);
        alreadyRead.setType(NotificationType.DELIVERED);
        alreadyRead.setTitle("Đã giao");
        alreadyRead.setRead(true);
        alreadyRead.setReadAt(firstReadAt);

        when(notificationRepository.findByIdAndUserId(readId, userId)).thenReturn(Optional.of(alreadyRead));
        NotificationResponse idempotent = service().markAsRead(userId, readId);
        assertEquals(firstReadAt, idempotent.readAt());
        verify(notificationRepository, never()).saveAndFlush(alreadyRead);

        when(notificationRepository.findByIdAndUserId(otherId, userId)).thenReturn(Optional.empty());
        AppException ex = assertThrows(AppException.class, () -> service().markAsRead(userId, otherId));
        assertEquals(ErrorCode.NOTIFICATION_NOT_FOUND, ex.getErrorCode());

        when(notificationRepository.markAllRead(eq(userId), any(Instant.class))).thenReturn(4);
        MarkAllReadResponse allRes = service().markAllAsRead(userId);
        assertEquals(4, allRes.updatedCount());

        UUID orderId = UUID.randomUUID();
        Instant since = Instant.parse("2026-12-13T10:00:00Z");
        when(notificationRepository.existsByOrderIdAndTypeAndTitleStartingWithAndCreatedAtAfter(
                orderId, NotificationType.DOC_REQUIRED, "Nhắc", since)).thenReturn(true);
        assertTrue(service().existsSince(orderId, NotificationType.DOC_REQUIRED, "Nhắc", since));
    }
}

