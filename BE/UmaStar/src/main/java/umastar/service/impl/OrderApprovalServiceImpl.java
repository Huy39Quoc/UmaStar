package umastar.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.request.ApproveOrderRequest;
import umastar.dto.request.AssignOrderRequest;
import umastar.dto.request.RejectOrderRequest;
import umastar.dto.response.OrderResponse;
import umastar.entity.LegalDocument;
import umastar.entity.OrderHorse;
import umastar.entity.Regulation;
import umastar.entity.TransportOrder;
import umastar.entity.User;
import umastar.enums.ApprovalStatus;
import umastar.enums.DocType;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.UserStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.OrderMapper;
import umastar.repository.LegalDocumentRepository;
import umastar.repository.RegulationRepository;
import umastar.repository.TransportOrderRepository;
import umastar.repository.UserRepository;
import umastar.service.NotificationService;
import umastar.service.OrderApprovalService;
import umastar.statemachine.OrderStateMachine;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class OrderApprovalServiceImpl implements OrderApprovalService {

    /** Giấy tờ loại OTHER cần một mô tả; quy định chỉ ghi "giấy tờ khác" nên dùng mô tả chung này. */
    static final String OTHER_DOC_DESCRIPTION = "Giấy tờ khác theo quy định của nước đến";

    private final TransportOrderRepository orderRepository;
    private final UserRepository userRepository;
    private final RegulationRepository regulationRepository;
    private final LegalDocumentRepository legalDocumentRepository;
    private final OrderMapper orderMapper;
    private final NotificationService notificationService;
    private final Clock clock;

    @Autowired
    public OrderApprovalServiceImpl(TransportOrderRepository orderRepository,
                                    UserRepository userRepository,
                                    RegulationRepository regulationRepository,
                                    LegalDocumentRepository legalDocumentRepository,
                                    OrderMapper orderMapper,
                                    NotificationService notificationService) {
        this(orderRepository, userRepository, regulationRepository, legalDocumentRepository, orderMapper,
                notificationService, Clock.systemUTC());
    }

    OrderApprovalServiceImpl(TransportOrderRepository orderRepository,
                             UserRepository userRepository,
                             RegulationRepository regulationRepository,
                             LegalDocumentRepository legalDocumentRepository,
                             OrderMapper orderMapper,
                             NotificationService notificationService,
                             Clock clock) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.regulationRepository = regulationRepository;
        this.legalDocumentRepository = legalDocumentRepository;
        this.orderMapper = orderMapper;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    /** Mọi kiểm tra (trạng thái, người phụ trách) chạy TRƯỚC khi gán dữ liệu và sinh giấy tờ, nên lỗi thì đơn không bị đổi dở. */
    @Override
    @Transactional
    public OrderResponse approveOrder(UUID managerId, UUID orderId, ApproveOrderRequest request) {
        TransportOrder order = findOrder(orderId);
        OrderStateMachine.requireTransition(order.getStatus(), OrderStatus.APPROVED);
        User specialist = requireAssignee(request.specialistId(), Role.TRANSPORT_SPECIALIST, "Chuyên viên thủ tục & kiểm dịch");
        User coordinator = requireAssignee(request.coordinatorId(), Role.FLEET_COORDINATOR, "Điều phối viên đội xe");

        Set<DocType> requiredDocs = requiredDocTypes(order);
        OrderStatus target = requiredDocs.isEmpty() ? OrderStatus.READY : OrderStatus.DOC_PROCESSING;
        OrderStateMachine.requireTransition(OrderStatus.APPROVED, target);

        Instant now = clock.instant();
        order.setStatus(target);
        order.setQuotedPrice(request.quotedPrice());
        order.setCurrency(request.currency());
        order.setApprovedBy(userRepository.getReferenceById(managerId));
        order.setApprovedAt(now);
        order.setSpecialist(specialist);
        order.setCoordinator(coordinator);
        order.setAssignedAt(now);
        legalDocumentRepository.saveAll(buildMissingDocuments(order, requiredDocs));
        TransportOrder saved = orderRepository.saveAndFlush(order);

        notifyApproved(saved, target, specialist, coordinator);
        return orderMapper.toOrderResponse(saved);
    }

    @Override
    @Transactional
    public OrderResponse rejectOrder(UUID orderId, RejectOrderRequest request) {
        TransportOrder order = findOrder(orderId);
        OrderStateMachine.requireTransition(order.getStatus(), OrderStatus.REJECTED);

        order.setStatus(OrderStatus.REJECTED);
        order.setRejectReason(request.reason());
        TransportOrder saved = orderRepository.saveAndFlush(order);

        notificationService.notify(saved.getCustomer().getUser().getId(), NotificationType.STATUS_UPDATE,
                "Đơn " + saved.getOrderCode() + " bị từ chối", "Lý do: " + request.reason(), saved.getId(), null);
        return orderMapper.toOrderResponse(saved);
    }

    @Override
    @Transactional
    public OrderResponse assignOrder(UUID orderId, AssignOrderRequest request) {
        if (request.specialistId() == null && request.coordinatorId() == null) {
            throw new AppException(ErrorCode.INVALID_REQUEST, "Vui lòng chọn ít nhất một người để phân công");
        }
        TransportOrder order = findOrder(orderId);
        if (order.getStatus() == OrderStatus.PENDING || !OrderStateMachine.ACTIVE_STATUSES.contains(order.getStatus())) {
            throw new AppException(ErrorCode.ORDER_NOT_ASSIGNABLE);
        }
        User newSpecialist = request.specialistId() == null ? null
                : requireAssignee(request.specialistId(), Role.TRANSPORT_SPECIALIST, "Chuyên viên thủ tục & kiểm dịch");
        User newCoordinator = request.coordinatorId() == null ? null
                : requireAssignee(request.coordinatorId(), Role.FLEET_COORDINATOR, "Điều phối viên đội xe");

        boolean specialistChanged = newSpecialist != null && !isSamePerson(order.getSpecialist(), newSpecialist);
        boolean coordinatorChanged = newCoordinator != null && !isSamePerson(order.getCoordinator(), newCoordinator);
        if (specialistChanged) {
            order.setSpecialist(newSpecialist);
        }
        if (coordinatorChanged) {
            order.setCoordinator(newCoordinator);
        }
        if (specialistChanged || coordinatorChanged) {
            order.setAssignedAt(clock.instant());
        }
        TransportOrder saved = orderRepository.saveAndFlush(order);

        if (specialistChanged) {
            notifyAssigned(newSpecialist, saved, "Bạn được phân công phụ trách hồ sơ pháp lý của đơn ");
        }
        if (coordinatorChanged) {
            notifyAssigned(newCoordinator, saved, "Bạn được phân công điều phối đơn ");
        }
        return orderMapper.toOrderResponse(saved);
    }

    private TransportOrder findOrder(UUID orderId) {
        return orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));
    }

    /** Người được phân công phải tồn tại, đúng vai trò và đang hoạt động. */
    private User requireAssignee(UUID userId, Role expectedRole, String roleLabel) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        if (user.getRole() != expectedRole || user.getStatus() != UserStatus.ACTIVE) {
            throw new AppException(ErrorCode.ORDER_INVALID_ASSIGNEE,
                    roleLabel + " phải là tài khoản " + expectedRole + " đang hoạt động");
        }
        return user;
    }

    private static boolean isSamePerson(User current, User candidate) {
        return current != null && current.getId().equals(candidate.getId());
    }

    /** Hợp các loại giấy tờ bắt buộc của mọi quy định đang áp dụng cho nước/thành phố đến tại ngày hôm nay (UTC). */
    private Set<DocType> requiredDocTypes(TransportOrder order) {
        List<Regulation> regulations = regulationRepository.findApplicableRegulations(
                order.getDestCountry().getId(), order.getDestCity().getId(), LocalDate.now(clock.withZone(ZoneOffset.UTC)));
        Set<DocType> docTypes = EnumSet.noneOf(DocType.class);
        for (Regulation regulation : regulations) {
            docTypes.addAll(regulation.getRequiredDocTypes());
        }
        return docTypes;
    }

    /** Mỗi ngựa trong đơn cần đủ từng loại giấy tờ bắt buộc, khởi tạo ở trạng thái MISSING. */
    private static List<LegalDocument> buildMissingDocuments(TransportOrder order, Set<DocType> docTypes) {
        List<LegalDocument> documents = new ArrayList<>();
        for (OrderHorse orderHorse : order.getOrderHorses()) {
            for (DocType docType : docTypes) {
                LegalDocument document = new LegalDocument();
                document.setOrder(order);
                document.setHorse(orderHorse.getHorse());
                document.setDocType(docType);
                if (docType == DocType.OTHER) {
                    document.setDocTypeOther(OTHER_DOC_DESCRIPTION);
                }
                document.setApprovalStatus(ApprovalStatus.MISSING);
                documents.add(document);
            }
        }
        return documents;
    }

    private void notifyApproved(TransportOrder order, OrderStatus status, User specialist, User coordinator) {
        String price = order.getQuotedPrice().toPlainString() + " " + order.getCurrency();
        if (status == OrderStatus.DOC_PROCESSING) {
            notificationService.notify(order.getCustomer().getUser().getId(), NotificationType.DOC_REQUIRED,
                    "Đơn " + order.getOrderCode() + " đã được duyệt",
                    "Giá báo: " + price + ". Vui lòng bổ sung giấy tờ cho từng ngựa theo quy định của nước đến.",
                    order.getId(), null);
        } else {
            notificationService.notify(order.getCustomer().getUser().getId(), NotificationType.STATUS_UPDATE,
                    "Đơn " + order.getOrderCode() + " đã được duyệt",
                    "Giá báo: " + price + ". Điểm đến không yêu cầu thêm giấy tờ, đơn đã sẵn sàng vận chuyển.",
                    order.getId(), null);
        }
        notifyAssigned(specialist, order, "Bạn được phân công phụ trách hồ sơ pháp lý của đơn ");
        notifyAssigned(coordinator, order, "Bạn được phân công điều phối đơn ");
    }

    private void notifyAssigned(User assignee, TransportOrder order, String messagePrefix) {
        notificationService.notify(assignee.getId(), NotificationType.ORDER_UPDATE,
                "Bạn được phân công đơn " + order.getOrderCode(), messagePrefix + order.getOrderCode(), order.getId(), null);
    }
}
