package umastar.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.config.JobProperties;
import umastar.entity.LegalDocument;
import umastar.entity.TransportOrder;
import umastar.entity.User;
import umastar.enums.ApprovalStatus;
import umastar.enums.DocType;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.UserStatus;
import umastar.repository.LegalDocumentRepository;
import umastar.repository.TransportOrderRepository;
import umastar.repository.UserRepository;
import umastar.service.NotificationService;
import umastar.service.ReminderService;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ReminderServiceImpl implements ReminderService {

    /** Cửa sổ nhắc: trong vòng 7 ngày tới; còn không quá 3 ngày là mức khẩn. */
    static final int WINDOW_DAYS = 7;
    static final int URGENT_DAYS = 3;

    static final String EXPIRING_PREFIX_7 = "Giấy tờ sắp hết hạn (còn ≤ 7 ngày)";
    static final String EXPIRING_PREFIX_3 = "Giấy tờ sắp hết hạn (còn ≤ 3 ngày)";
    static final String MISSING_PREFIX_7 = "Nhắc bổ sung giấy tờ (≤ 7 ngày trước khởi hành)";
    static final String MISSING_PREFIX_3 = "Nhắc bổ sung giấy tờ (≤ 3 ngày trước khởi hành)";
    static final String PENDING_PREFIX = "Đơn chờ duyệt quá hạn";

    private static final Set<OrderStatus> EXPIRY_ORDER_STATUSES = EnumSet.of(
            OrderStatus.APPROVED, OrderStatus.DOC_PROCESSING, OrderStatus.READY, OrderStatus.IN_TRANSIT);
    private static final Set<ApprovalStatus> EXPIRY_APPROVALS = EnumSet.of(
            ApprovalStatus.SUBMITTED, ApprovalStatus.UNDER_REVIEW, ApprovalStatus.APPROVED);
    private static final Set<OrderStatus> MISSING_ORDER_STATUSES = EnumSet.of(OrderStatus.APPROVED, OrderStatus.DOC_PROCESSING);

    private final LegalDocumentRepository documentRepository;
    private final TransportOrderRepository orderRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final JobProperties properties;
    private final Clock clock;

    @Autowired
    public ReminderServiceImpl(LegalDocumentRepository documentRepository,
                               TransportOrderRepository orderRepository,
                               UserRepository userRepository,
                               NotificationService notificationService,
                               JobProperties properties) {
        this(documentRepository, orderRepository, userRepository, notificationService, properties, Clock.systemUTC());
    }

    ReminderServiceImpl(LegalDocumentRepository documentRepository,
                        TransportOrderRepository orderRepository,
                        UserRepository userRepository,
                        NotificationService notificationService,
                        JobProperties properties,
                        Clock clock) {
        this.documentRepository = documentRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public int remindExpiringDocuments() {
        Instant now = clock.instant();
        LocalDate today = LocalDate.ofInstant(now, properties.zoneId());
        List<LegalDocument> documents = documentRepository.findExpiringBetween(
                today, today.plusDays(WINDOW_DAYS), EXPIRY_APPROVALS, EXPIRY_ORDER_STATUSES);

        Map<UUID, List<LegalDocument>> byOrder = new LinkedHashMap<>();
        for (LegalDocument d : documents) {
            byOrder.computeIfAbsent(d.getOrder().getId(), id -> new ArrayList<>()).add(d);
        }
        int sent = 0;
        for (List<LegalDocument> orderDocs : byOrder.values()) {
            TransportOrder order = orderDocs.get(0).getOrder();
            orderDocs.sort(Comparator.comparing(LegalDocument::getExpiryDate));
            long daysLeft = ChronoUnit.DAYS.between(today, orderDocs.get(0).getExpiryDate());
            boolean urgent = daysLeft <= URGENT_DAYS;
            String prefix = urgent ? EXPIRING_PREFIX_3 : EXPIRING_PREFIX_7;
            if (alreadyReminded(order, NotificationType.DOC_REQUIRED, prefix, now, Duration.ofDays(urgent ? URGENT_DAYS : WINDOW_DAYS))) {
                continue;
            }
            StringBuilder message = new StringBuilder("Các giấy tờ sau sắp hết hạn, vui lòng gia hạn hoặc bổ sung:");
            for (LegalDocument d : orderDocs) {
                message.append("\n- ").append(describe(d)).append(" hết hạn ngày ").append(d.getExpiryDate());
            }
            notificationService.notifyUsers(customerAndSpecialist(order), NotificationType.DOC_REQUIRED,
                    prefix + ": đơn " + order.getOrderCode(), message.toString(), order.getId(), null);
            sent++;
        }
        return sent;
    }

    @Override
    @Transactional
    public int remindMissingDocuments() {
        Instant now = clock.instant();
        List<TransportOrder> orders = orderRepository.findByStatusInAndRequestedDepartureBetween(
                MISSING_ORDER_STATUSES, now, now.plus(Duration.ofDays(WINDOW_DAYS)));
        int sent = 0;
        for (TransportOrder order : orders) {
            boolean urgent = !order.getRequestedDeparture().isAfter(now.plus(Duration.ofDays(URGENT_DAYS)));
            String prefix = urgent ? MISSING_PREFIX_3 : MISSING_PREFIX_7;
            if (alreadyReminded(order, NotificationType.DOC_REQUIRED, prefix, now, Duration.ofDays(urgent ? URGENT_DAYS : WINDOW_DAYS))) {
                continue;
            }
            notificationService.notifyUsers(customerAndSpecialist(order), NotificationType.DOC_REQUIRED,
                    prefix + ": đơn " + order.getOrderCode(),
                    "Đơn còn giấy tờ chưa hoàn tất, dự kiến khởi hành " + order.getRequestedDeparture()
                            + ". Vui lòng bổ sung giấy tờ còn thiếu.",
                    order.getId(), null);
            sent++;
        }
        return sent;
    }

    @Override
    @Transactional
    public int remindPendingOrders() {
        Instant now = clock.instant();
        List<TransportOrder> orders = orderRepository.findByStatusAndCreatedAtBefore(
                OrderStatus.PENDING, now.minus(Duration.ofDays(properties.getPendingOrderReminderDays())));
        if (orders.isEmpty()) {
            return 0;
        }
        List<UUID> managers = userRepository.findIdsByRoleAndStatus(Role.LOGISTICS_MANAGER, UserStatus.ACTIVE);
        if (managers.isEmpty()) {
            return 0;
        }
        Duration cooldown = Duration.ofHours(properties.getPendingOrderReminderCooldownHours());
        int sent = 0;
        for (TransportOrder order : orders) {
            if (alreadyReminded(order, NotificationType.ORDER_UPDATE, PENDING_PREFIX, now, cooldown)) {
                continue;
            }
            long waitedDays = Duration.between(order.getCreatedAt(), now).toDays();
            notificationService.notifyUsers(managers, NotificationType.ORDER_UPDATE,
                    PENDING_PREFIX + ": đơn " + order.getOrderCode(),
                    "Đơn đã chờ duyệt " + waitedDays + " ngày. Vui lòng báo giá và phân công phụ trách.",
                    order.getId(), null);
            sent++;
        }
        return sent;
    }

    // ===================== hỗ trợ =====================

    private boolean alreadyReminded(TransportOrder order, NotificationType type, String prefix, Instant now, Duration window) {
        return notificationService.existsSince(order.getId(), type, prefix, now.minus(window));
    }

    /** Khách hàng đặt đơn và Specialist phụ trách (nếu đã phân công). */
    private static List<UUID> customerAndSpecialist(TransportOrder order) {
        List<UUID> recipients = new ArrayList<>();
        if (order.getCustomer() != null && order.getCustomer().getUser() != null) {
            recipients.add(order.getCustomer().getUser().getId());
        }
        User specialist = order.getSpecialist();
        if (specialist != null) {
            recipients.add(specialist.getId());
        }
        return recipients;
    }

    private static String describe(LegalDocument d) {
        String type = d.getDocType() == DocType.OTHER && d.getDocTypeOther() != null ? d.getDocTypeOther() : String.valueOf(d.getDocType());
        return d.getHorse() == null ? type : type + " của ngựa " + d.getHorse().getName();
    }
}
