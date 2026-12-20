package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionOperations;
import umastar.config.JobProperties;
import umastar.entity.Customer;
import umastar.entity.Handover;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.User;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.repository.HandoverRepository;
import umastar.service.NotificationService;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HandoverAutoConfirmServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-20T03:30:00Z");

    @Mock
    private HandoverRepository handoverRepository;
    @Mock
    private NotificationService notificationService;

    private final TransactionOperations directTx = new TransactionOperations() {
        @Override
        public <T> T execute(TransactionCallback<T> action) {
            return action.doInTransaction(new SimpleTransactionStatus());
        }
    };

    @Test
    void autoConfirmOverdueConfirmsUnconfirmedAndCompletesOrderWhenAllConfirmed() {
        JobProperties props = new JobProperties();
        props.setAutoConfirmDays(7);
        Instant cutoff = Instant.parse("2026-12-13T03:30:00Z");

        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        UUID custUserId = UUID.randomUUID();
        UUID coordId = UUID.randomUUID();

        Handover overdue = handover(id1, custUserId, coordId, false, OrderStatus.DELIVERED);
        Handover alreadyConfirmed = handover(id2, custUserId, coordId, true, OrderStatus.DELIVERED);

        when(handoverRepository.findUnconfirmedHandedOverBefore(cutoff)).thenReturn(List.of(id1, id2));
        when(handoverRepository.lockById(id1)).thenReturn(Optional.of(overdue));
        when(handoverRepository.lockById(id2)).thenReturn(Optional.of(alreadyConfirmed));
        when(handoverRepository.saveAndFlush(overdue)).thenReturn(overdue);
        when(handoverRepository.existsByOrderIdAndConfirmedByCustomerFalse(overdue.getOrder().getId())).thenReturn(false);

        int count = new HandoverAutoConfirmServiceImpl(
                handoverRepository, notificationService, directTx, props, Clock.fixed(NOW, ZoneOffset.UTC))
                .autoConfirmOverdue();

        assertEquals(1, count);
        assertTrue(overdue.isConfirmedByCustomer());
        assertEquals(NOW, overdue.getConfirmedAt());
        assertEquals(OrderStatus.COMPLETED, overdue.getOrder().getStatus());
        verify(notificationService).notifyUsers(
                eq(List.of(custUserId, coordId)),
                eq(NotificationType.ORDER_UPDATE),
                any(),
                any(),
                eq(overdue.getOrder().getId()),
                eq(overdue.getTrip().getId()));
    }

    private static Handover handover(UUID id, UUID custUserId, UUID coordId, boolean confirmed, OrderStatus orderStatus) {
        User custUser = new User();
        custUser.setId(custUserId);
        Customer customer = new Customer();
        customer.setUser(custUser);
        User coord = new User();
        coord.setId(coordId);

        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode("ORD-AUTO-1");
        order.setCustomer(customer);
        order.setCoordinator(coord);
        order.setStatus(orderStatus);

        Trip trip = new Trip();
        trip.setId(UUID.randomUUID());
        trip.setSequenceNo(1);

        Handover h = new Handover();
        h.setId(id);
        h.setOrder(order);
        h.setTrip(trip);
        h.setConfirmedByCustomer(confirmed);
        return h;
    }
}

