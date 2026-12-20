package umastar.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;
import umastar.config.JobProperties;
import umastar.entity.Handover;
import umastar.entity.TransportOrder;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.repository.HandoverRepository;
import umastar.service.HandoverAutoConfirmService;
import umastar.service.NotificationService;
import umastar.statemachine.OrderStateMachine;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class HandoverAutoConfirmServiceImpl implements HandoverAutoConfirmService {

    private static final Logger log = LoggerFactory.getLogger(HandoverAutoConfirmServiceImpl.class);

    private final HandoverRepository handoverRepository;
    private final NotificationService notificationService;
    private final TransactionOperations transactions;
    private final JobProperties properties;
    private final Clock clock;

    @Autowired
    public HandoverAutoConfirmServiceImpl(HandoverRepository handoverRepository,
                                          NotificationService notificationService,
                                          TransactionOperations transactions,
                                          JobProperties properties) {
        this(handoverRepository, notificationService, transactions, properties, Clock.systemUTC());
    }

    HandoverAutoConfirmServiceImpl(HandoverRepository handoverRepository,
                                   NotificationService notificationService,
                                   TransactionOperations transactions,
                                   JobProperties properties,
                                   Clock clock) {
        this.handoverRepository = handoverRepository;
        this.notificationService = notificationService;
        this.transactions = transactions;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public int autoConfirmOverdue() {
        Instant now = clock.instant();
        List<UUID> ids = handoverRepository.findUnconfirmedHandedOverBefore(now.minus(Duration.ofDays(properties.getAutoConfirmDays())));
        int confirmed = 0;
        for (UUID id : ids) {
            try {
                if (Boolean.TRUE.equals(transactions.execute(status -> autoConfirm(id, now)))) {
                    confirmed++;
                }
            } catch (RuntimeException e) {
                log.error("Không thể tự xác nhận biên bản bàn giao {}", id, e);
            }
        }
        return confirmed;
    }

    /** Khóa biên bản, bỏ qua nếu khách vừa xác nhận xong; xác nhận rồi mới xét hoàn tất đơn. */
    private boolean autoConfirm(UUID handoverId, Instant now) {
        Handover handover = handoverRepository.lockById(handoverId).orElse(null);
        if (handover == null || handover.isConfirmedByCustomer()) {
            return false;
        }
        handover.setConfirmedByCustomer(true);
        handover.setConfirmedAt(now);
        handoverRepository.saveAndFlush(handover);

        TransportOrder order = handover.getOrder();
        boolean completed = false;
        if (order.getStatus() == OrderStatus.DELIVERED && !handoverRepository.existsByOrderIdAndConfirmedByCustomerFalse(order.getId())) {
            OrderStateMachine.requireTransition(order.getStatus(), OrderStatus.COMPLETED);
            order.setStatus(OrderStatus.COMPLETED);
            completed = true;
        }
        notifyAutoConfirmed(handover, order, completed);
        return true;
    }

    private void notifyAutoConfirmed(Handover handover, TransportOrder order, boolean completed) {
        List<UUID> recipients = new ArrayList<>();
        if (order.getCustomer() != null && order.getCustomer().getUser() != null) {
            recipients.add(order.getCustomer().getUser().getId());
        }
        if (order.getCoordinator() != null) {
            recipients.add(order.getCoordinator().getId());
        }
        notificationService.notifyUsers(recipients, NotificationType.ORDER_UPDATE,
                (completed ? "Đơn " + order.getOrderCode() + " đã hoàn tất" : "Biên bản bàn giao chuyến " + handover.getTrip().getSequenceNo()
                        + " của đơn " + order.getOrderCode() + " đã được tự động xác nhận"),
                "Khách hàng không phản hồi trong " + properties.getAutoConfirmDays() + " ngày kể từ khi bàn giao nên hệ thống tự động xác nhận.",
                order.getId(), handover.getTrip().getId());
    }
}
