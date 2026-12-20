package umastar.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.request.ConfirmHandoverRequest;
import umastar.dto.request.CreateHandoverRequest;
import umastar.dto.response.HandoverResponse;
import umastar.entity.Handover;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripStatusLog;
import umastar.entity.TripStop;
import umastar.entity.User;
import umastar.entity.Vehicle;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.StopStatus;
import umastar.enums.StopType;
import umastar.enums.TripLogStatus;
import umastar.enums.TripStatus;
import umastar.enums.VehicleStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.HandoverMapper;
import umastar.repository.HandoverRepository;
import umastar.repository.TripRepository;
import umastar.repository.TripStatusLogRepository;
import umastar.service.HandoverService;
import umastar.service.NotificationService;
import umastar.statemachine.OrderStateMachine;
import umastar.statemachine.TripStateMachine;
import umastar.storage.StoredImageUrlPolicy;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class HandoverServiceImpl implements HandoverService {

    private final TripRepository tripRepository;
    private final HandoverRepository handoverRepository;
    private final TripStatusLogRepository statusLogRepository;
    private final HandoverMapper mapper;
    private final StoredImageUrlPolicy imageUrlPolicy;
    private final NotificationService notificationService;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public HandoverServiceImpl(TripRepository tripRepository,
                               HandoverRepository handoverRepository,
                               TripStatusLogRepository statusLogRepository,
                               HandoverMapper mapper,
                               StoredImageUrlPolicy imageUrlPolicy,
                               NotificationService notificationService) {
        this(tripRepository, handoverRepository, statusLogRepository, mapper, imageUrlPolicy, notificationService, Clock.systemUTC());
    }

    HandoverServiceImpl(TripRepository tripRepository,
                        HandoverRepository handoverRepository,
                        TripStatusLogRepository statusLogRepository,
                        HandoverMapper mapper,
                        StoredImageUrlPolicy imageUrlPolicy,
                        NotificationService notificationService,
                        Clock clock) {
        this.tripRepository = tripRepository;
        this.handoverRepository = handoverRepository;
        this.statusLogRepository = statusLogRepository;
        this.mapper = mapper;
        this.imageUrlPolicy = imageUrlPolicy;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    /**
     * Thứ tự kiểm tra: chuyến → người lập được phân công → chưa có biên bản → chuyến đang trên đường → đã đến điểm đích → chữ ký/ảnh hợp
     * lệ; chỉ ghi sau khi mọi kiểm tra qua.
     */
    @Override
    @Transactional
    public HandoverResponse createHandover(UUID userId, UUID tripId, CreateHandoverRequest request) {
        Trip trip = tripRepository.findWithDetailsById(tripId).orElseThrow(() -> new AppException(ErrorCode.TRIP_NOT_FOUND));
        User actor = TripExecutionServiceImpl.requireAssignedStaff(trip, userId);
        if (handoverRepository.existsByTripId(tripId)) {
            throw new AppException(ErrorCode.HANDOVER_ALREADY_EXISTS);
        }
        TripStateMachine.requireTransition(trip.getStatus(), TripStatus.DELIVERED);
        TripStop destination = findDestination(trip);
        if (destination == null || destination.getStatus() != StopStatus.ARRIVED) {
            throw new AppException(ErrorCode.HANDOVER_DESTINATION_NOT_ARRIVED);
        }
        if (!imageUrlPolicy.isValidSignature(request.signatureUrl())) {
            throw new AppException(ErrorCode.HANDOVER_INVALID, "Đường dẫn chữ ký người nhận không hợp lệ");
        }
        if (!imageUrlPolicy.isValid(request.photoUrl())) {
            throw new AppException(ErrorCode.HANDOVER_INVALID, "Đường dẫn ảnh bàn giao không hợp lệ");
        }

        Instant now = clock.instant();
        trip.setStatus(TripStatus.DELIVERED);
        trip.setActualEnd(now);
        Vehicle vehicle = trip.getVehicle();
        if (vehicle != null && vehicle.getStatus() == VehicleStatus.IN_USE) {
            vehicle.setStatus(VehicleStatus.AVAILABLE);
        }
        Trip saved = tripRepository.saveAndFlush(trip);

        String location = request.handoverLocation() != null ? request.handoverLocation() : destination.getLocationName();
        Handover handover = handoverRepository.save(mapper.toNewHandover(saved, actor, now, location, request));
        statusLogRepository.save(deliveredLog(saved, destination, actor, now));

        TransportOrder order = saved.getOrder();
        boolean orderDelivered = allTripsDelivered(order.getId());
        if (orderDelivered) {
            OrderStateMachine.requireTransition(order.getStatus(), OrderStatus.DELIVERED);
            order.setStatus(OrderStatus.DELIVERED);
        }
        notifyDelivered(saved, order, orderDelivered);
        return mapper.toResponse(handover);
    }

    @Override
    @Transactional(readOnly = true)
    public HandoverResponse getHandoverByTrip(UUID userId, Role role, UUID tripId) {
        Trip trip = tripRepository.findWithDetailsById(tripId).orElseThrow(() -> new AppException(ErrorCode.TRIP_NOT_FOUND));
        TripAccess.requireCanView(trip, userId, role);
        Handover handover = handoverRepository.findByTripId(tripId).orElseThrow(() -> new AppException(ErrorCode.HANDOVER_NOT_FOUND));
        return mapper.toResponse(handover);
    }

    /** Thứ tự kiểm tra: khóa biên bản → đúng khách chủ đơn → chưa xác nhận; ghi xác nhận rồi mới xét hoàn tất đơn. */
    @Override
    @Transactional
    public HandoverResponse confirmHandover(UUID userId, UUID handoverId, ConfirmHandoverRequest request) {
        Handover handover = handoverRepository.lockById(handoverId).orElseThrow(() -> new AppException(ErrorCode.HANDOVER_NOT_FOUND));
        TransportOrder order = handover.getOrder();
        if (!TripAccess.isOrderOwner(order, userId)) {
            throw new AppException(ErrorCode.HANDOVER_NOT_FOUND);
        }
        if (handover.isConfirmedByCustomer()) {
            throw new AppException(ErrorCode.HANDOVER_ALREADY_CONFIRMED);
        }

        handover.setConfirmedByCustomer(true);
        handover.setConfirmedAt(clock.instant());
        if (request != null) {
            handover.setRating(request.rating() == null ? null : request.rating().shortValue());
            handover.setFeedback(request.feedback());
        }
        Handover saved = handoverRepository.saveAndFlush(handover);

        boolean completed = false;
        if (order.getStatus() == OrderStatus.DELIVERED && !handoverRepository.existsByOrderIdAndConfirmedByCustomerFalse(order.getId())) {
            OrderStateMachine.requireTransition(order.getStatus(), OrderStatus.COMPLETED);
            order.setStatus(OrderStatus.COMPLETED);
            completed = true;
        }
        notifyConfirmed(saved, order, completed);
        return mapper.toResponse(saved);
    }

    // ===================== hỗ trợ =====================

    /** Điểm DESTINATION cuối cùng theo thứ tự; null nếu chuyến không có (không xảy ra với chuyến đã xác nhận). */
    private static TripStop findDestination(Trip trip) {
        return trip.getStops().stream()
                .filter(s -> s.getStopType() == StopType.DESTINATION)
                .max(Comparator.comparingInt(TripStop::getSequenceNo))
                .orElse(null);
    }

    /** Mọi chuyến chưa hủy của đơn đều đã DELIVERED (chuyến vừa bàn giao đã được đặt DELIVERED trong bộ nhớ). */
    private boolean allTripsDelivered(UUID orderId) {
        return tripRepository.findByOrderIdOrderBySequenceNoAsc(orderId).stream()
                .filter(t -> t.getStatus() != TripStatus.CANCELLED)
                .allMatch(t -> t.getStatus() == TripStatus.DELIVERED);
    }

    /** Mốc DELIVERED do người thực hiện chuyến tự ghi khi bàn giao nên {@code manual=false}. */
    private static TripStatusLog deliveredLog(Trip trip, TripStop destination, User actor, Instant now) {
        TripStatusLog log = new TripStatusLog();
        log.setTrip(trip);
        log.setStop(destination);
        log.setStatus(TripLogStatus.DELIVERED);
        log.setReportedBy(actor);
        log.setReportedAt(now);
        log.setLatitude(destination.getLatitude());
        log.setLongitude(destination.getLongitude());
        log.setManual(false);
        return log;
    }

    // ===================== thông báo =====================

    /** Coordinator luôn được báo chuyến đã giao; khi đủ mọi chuyến thì đơn DELIVERED và báo cả Customer. */
    private void notifyDelivered(Trip trip, TransportOrder order, boolean orderDelivered) {
        List<UUID> recipients = new ArrayList<>();
        if (order.getCoordinator() != null) {
            recipients.add(order.getCoordinator().getId());
        }
        if (orderDelivered) {
            if (order.getCustomer() != null && order.getCustomer().getUser() != null) {
                recipients.add(order.getCustomer().getUser().getId());
            }
            notificationService.notifyUsers(recipients, NotificationType.DELIVERED,
                    "Đơn " + order.getOrderCode() + " đã được giao",
                    "Tất cả các chuyến của đơn đã bàn giao. Vui lòng xác nhận và đánh giá biên bản bàn giao.",
                    order.getId(), trip.getId());
        } else {
            notificationService.notifyUsers(recipients, NotificationType.STATUS_UPDATE,
                    "Chuyến " + trip.getSequenceNo() + " của đơn " + order.getOrderCode() + " đã bàn giao",
                    "Chuyến đã đến điểm đích và hoàn tất bàn giao.",
                    order.getId(), trip.getId());
        }
    }

    private void notifyConfirmed(Handover handover, TransportOrder order, boolean completed) {
        if (order.getCoordinator() == null) {
            return;
        }
        Trip trip = handover.getTrip();
        String rating = handover.getRating() == null ? "" : " Đánh giá: " + handover.getRating() + "/5.";
        notificationService.notify(order.getCoordinator().getId(), NotificationType.ORDER_UPDATE,
                completed ? "Đơn " + order.getOrderCode() + " đã hoàn tất"
                        : "Khách đã xác nhận bàn giao chuyến " + trip.getSequenceNo() + " của đơn " + order.getOrderCode(),
                "Khách hàng đã xác nhận biên bản bàn giao." + rating,
                order.getId(), trip.getId());
    }
}
