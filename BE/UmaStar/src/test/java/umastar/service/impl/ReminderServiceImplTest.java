package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.config.JobProperties;
import umastar.entity.Customer;
import umastar.entity.Horse;
import umastar.entity.LegalDocument;
import umastar.entity.TransportOrder;
import umastar.entity.User;
import umastar.enums.DocType;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.UserStatus;
import umastar.repository.LegalDocumentRepository;
import umastar.repository.TransportOrderRepository;
import umastar.repository.UserRepository;
import umastar.service.NotificationService;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReminderServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-20T01:00:00Z"); // 08:00 Asia/Ho_Chi_Minh

    @Mock
    private LegalDocumentRepository documentRepository;
    @Mock
    private TransportOrderRepository orderRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;

    private ReminderServiceImpl service() {
        JobProperties props = new JobProperties();
        props.setZone("Asia/Ho_Chi_Minh");
        props.setPendingOrderReminderDays(3);
        props.setPendingOrderReminderCooldownHours(24);
        return new ReminderServiceImpl(documentRepository, orderRepository, userRepository, notificationService,
                props, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void remindExpiringDocumentsGroupsByOrderAndHonorsCooldown() {
        LocalDate today = LocalDate.of(2026, 12, 20);
        UUID custUserId = UUID.randomUUID();
        UUID specId = UUID.randomUUID();
        TransportOrder order1 = order("ORD-EXP-1", custUserId, specId, NOW.plusSeconds(3600));
        TransportOrder order2 = order("ORD-EXP-2", custUserId, specId, NOW.plusSeconds(3600));

        LegalDocument urgentDoc = doc(order1, "Equinox", DocType.HEALTH_CERT, today.plusDays(2));
        LegalDocument alreadyRemindedDoc = doc(order2, "Do Deuce", DocType.HORSE_PASSPORT, today.plusDays(6));

        when(documentRepository.findExpiringBetween(eq(today), eq(today.plusDays(7)), any(), any()))
                .thenReturn(List.of(urgentDoc, alreadyRemindedDoc));
        when(notificationService.existsSince(eq(order1.getId()), eq(NotificationType.DOC_REQUIRED),
                eq(ReminderServiceImpl.EXPIRING_PREFIX_3), any())).thenReturn(false);
        when(notificationService.existsSince(eq(order2.getId()), eq(NotificationType.DOC_REQUIRED),
                eq(ReminderServiceImpl.EXPIRING_PREFIX_7), any())).thenReturn(true);

        int sent = service().remindExpiringDocuments();
        assertEquals(1, sent);
        verify(notificationService).notifyUsers(
                eq(List.of(custUserId, specId)),
                eq(NotificationType.DOC_REQUIRED),
                eq(ReminderServiceImpl.EXPIRING_PREFIX_3 + ": đơn ORD-EXP-1"),
                any(),
                eq(order1.getId()),
                eq(null));
    }

    @Test
    void remindMissingDocumentsAndPendingOrdersRespectThresholdsAndCooldown() {
        UUID custUserId = UUID.randomUUID();
        UUID specId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();

        TransportOrder missingOrder = order("ORD-MISS-1", custUserId, specId, NOW.plusSeconds(2 * 86400L));
        when(orderRepository.findByStatusInAndRequestedDepartureBetween(any(), eq(NOW), any()))
                .thenReturn(List.of(missingOrder));
        when(notificationService.existsSince(eq(missingOrder.getId()), eq(NotificationType.DOC_REQUIRED),
                eq(ReminderServiceImpl.MISSING_PREFIX_3), any())).thenReturn(false);

        assertEquals(1, service().remindMissingDocuments());
        verify(notificationService).notifyUsers(
                eq(List.of(custUserId, specId)),
                eq(NotificationType.DOC_REQUIRED),
                eq(ReminderServiceImpl.MISSING_PREFIX_3 + ": đơn ORD-MISS-1"),
                any(),
                eq(missingOrder.getId()),
                eq(null));

        TransportOrder stalePending = order("ORD-PEND-1", custUserId, null, NOW.plusSeconds(10 * 86400L));
        stalePending.setCreatedAt(NOW.minusSeconds(4 * 86400L));
        stalePending.setStatus(OrderStatus.PENDING);

        when(orderRepository.findByStatusAndCreatedAtBefore(eq(OrderStatus.PENDING), any()))
                .thenReturn(List.of(stalePending));
        when(userRepository.findIdsByRoleAndStatus(Role.LOGISTICS_MANAGER, UserStatus.ACTIVE))
                .thenReturn(List.of(managerId));
        when(notificationService.existsSince(eq(stalePending.getId()), eq(NotificationType.ORDER_UPDATE),
                eq(ReminderServiceImpl.PENDING_PREFIX), any())).thenReturn(false);

        assertEquals(1, service().remindPendingOrders());
        verify(notificationService).notifyUsers(
                eq(List.of(managerId)),
                eq(NotificationType.ORDER_UPDATE),
                eq(ReminderServiceImpl.PENDING_PREFIX + ": đơn ORD-PEND-1"),
                any(),
                eq(stalePending.getId()),
                eq(null));
    }

    private static TransportOrder order(String code, UUID custUserId, UUID specId, Instant departure) {
        User custUser = new User();
        custUser.setId(custUserId);
        Customer cust = new Customer();
        cust.setUser(custUser);

        TransportOrder o = new TransportOrder();
        o.setId(UUID.randomUUID());
        o.setOrderCode(code);
        o.setCustomer(cust);
        if (specId != null) {
            User spec = new User();
            spec.setId(specId);
            o.setSpecialist(spec);
        }
        o.setRequestedDeparture(departure);
        return o;
    }

    private static LegalDocument doc(TransportOrder order, String horseName, DocType type, LocalDate expiry) {
        Horse h = new Horse();
        h.setName(horseName);
        LegalDocument d = new LegalDocument();
        d.setOrder(order);
        d.setHorse(h);
        d.setDocType(type);
        d.setExpiryDate(expiry);
        return d;
    }
}
