package umastar.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.request.CreateTripStatusLogRequest;
import umastar.dto.response.TripResponse;
import umastar.dto.response.TripStatusLogResponse;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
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
import umastar.mapper.TripMapper;
import umastar.mapper.TripStatusLogMapper;
import umastar.repository.TripRepository;
import umastar.repository.TripStatusLogRepository;
import umastar.service.NotificationService;
import umastar.service.TripExecutionService;
import umastar.statemachine.OrderStateMachine;
import umastar.statemachine.TripStateMachine;
import umastar.storage.StoredImageUrlPolicy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class TripExecutionServiceImpl implements TripExecutionService {

    private final TripRepository tripRepository;
    private final TripStatusLogRepository statusLogRepository;
    private final TripMapper tripMapper;
    private final TripStatusLogMapper statusLogMapper;
    private final StoredImageUrlPolicy imageUrlPolicy;
    private final NotificationService notificationService;
    private final Clock clock;

    /** Cho phép giờ báo cáo lệch nhẹ về phía tương lai (đồng hồ thiết bị chạy nhanh). */
    static final Duration MAX_FUTURE_SKEW = Duration.ofMinutes(5);
    /** Báo cáo muộn hơn mức này coi như không còn phản ánh tình hình thực tế. */
    static final Duration MAX_REPORT_AGE = Duration.ofHours(24);

    @Autowired
    public TripExecutionServiceImpl(TripRepository tripRepository,
                                    TripStatusLogRepository statusLogRepository,
                                    TripMapper tripMapper,
                                    TripStatusLogMapper statusLogMapper,
                                    StoredImageUrlPolicy imageUrlPolicy,
                                    NotificationService notificationService) {
        this(tripRepository, statusLogRepository, tripMapper, statusLogMapper, imageUrlPolicy,
                notificationService, Clock.systemUTC());
    }

    TripExecutionServiceImpl(TripRepository tripRepository,
                             TripStatusLogRepository statusLogRepository,
                             TripMapper tripMapper,
                             TripStatusLogMapper statusLogMapper,
                             StoredImageUrlPolicy imageUrlPolicy,
                             NotificationService notificationService,
                             Clock clock) {
        this.tripRepository = tripRepository;
        this.statusLogRepository = statusLogRepository;
        this.tripMapper = tripMapper;
        this.statusLogMapper = statusLogMapper;
        this.imageUrlPolicy = imageUrlPolicy;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    /** Thứ tự kiểm tra: chuyến → người gọi được phân công → chuyển trạng thái hợp lệ → đã xác nhận → đơn sẵn sàng → xe sẵn sàng; chỉ ghi sau khi mọi kiểm tra qua. */
    @Override
    @Transactional
    public TripResponse startTrip(UUID userId, UUID tripId) {
        Trip trip = tripRepository.findWithDetailsById(tripId).orElseThrow(() -> new AppException(ErrorCode.TRIP_NOT_FOUND));
        User actor = requireAssignedStaff(trip, userId);
        TripStateMachine.requireTransition(trip.getStatus(), TripStatus.DEPARTED);
        if (!trip.isConfirmed()) {
            throw new AppException(ErrorCode.TRIP_NOT_CONFIRMED);
        }
        TransportOrder order = trip.getOrder();
        requireOrderCanDepart(order);
        Vehicle vehicle = trip.getVehicle();
        if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
            throw new AppException(ErrorCode.TRIP_VEHICLE_UNAVAILABLE,
                    "Phương tiện " + vehicle.getCodeOrPlate() + " hiện không sẵn sàng");
        }

        Instant now = clock.instant();
        trip.setStatus(TripStatus.DEPARTED);
        trip.setActualStart(now);
        vehicle.setStatus(VehicleStatus.IN_USE);
        // Đơn chỉ chuyển một lần, ở chuyến đầu tiên xuất phát; các chuyến sau của cùng đơn thấy đơn đã IN_TRANSIT.
        if (order.getStatus() == OrderStatus.READY) {
            OrderStateMachine.requireTransition(order.getStatus(), OrderStatus.IN_TRANSIT);
            order.setStatus(OrderStatus.IN_TRANSIT);
        }
        TripStop origin = findOriginStop(trip);
        if (origin != null) {
            if (origin.getActualArrival() == null) {
                origin.setActualArrival(now);
            }
            origin.setActualDeparture(now);
            origin.setStatus(StopStatus.ARRIVED);
        }
        Trip saved = tripRepository.saveAndFlush(trip);

        statusLogRepository.save(departedLog(saved, origin, actor, now));
        notifyDeparture(saved, now);
        return tripMapper.toTripResponse(saved);
    }

    /** Thứ tự kiểm tra: chuyến → người báo → chuyến đang chạy → loại mốc → điểm dừng → giờ/tọa độ/ảnh → trạng thái & thứ tự điểm dừng; chỉ ghi khi mọi kiểm tra qua. */
    @Override
    @Transactional
    public TripStatusLogResponse reportStatusLog(UUID userId, Role role, UUID tripId, CreateTripStatusLogRequest request) {
        Trip trip = tripRepository.findWithDetailsById(tripId).orElseThrow(() -> new AppException(ErrorCode.TRIP_NOT_FOUND));
        boolean onBehalf = role == Role.FLEET_COORDINATOR;
        User reporter;
        if (onBehalf) {
            TripServiceImpl.requireAssignedCoordinator(trip.getOrder(), userId);
            reporter = trip.getOrder().getCoordinator();
        } else {
            reporter = requireAssignedStaff(trip, userId);
        }
        if (trip.getStatus() != TripStatus.DEPARTED && trip.getStatus() != TripStatus.IN_TRANSIT) {
            throw new AppException(ErrorCode.TRIP_NOT_IN_PROGRESS);
        }
        TripLogStatus status = request.status();
        if (status != TripLogStatus.ARRIVED_STOP && status != TripLogStatus.CUSTOMS_CLEARED) {
            throw new AppException(ErrorCode.TRIP_STATUS_LOG_INVALID,
                    "Chỉ báo được ARRIVED_STOP hoặc CUSTOMS_CLEARED; DEPARTED do bắt đầu chuyến ghi và DELIVERED do bàn giao ghi");
        }
        TripStop stop = trip.getStops().stream()
                .filter(s -> request.stopId().equals(s.getId()))
                .findFirst()
                .orElseThrow(() -> new AppException(ErrorCode.TRIP_STOP_NOT_FOUND));

        Instant now = clock.instant();
        Instant reportedAt = request.reportedAt() == null ? now : request.reportedAt();
        validateReportedAt(trip, stop, status, reportedAt, now);
        if ((request.latitude() == null) != (request.longitude() == null)) {
            throw new AppException(ErrorCode.TRIP_STATUS_LOG_INVALID, "Vĩ độ và kinh độ phải đi cùng nhau");
        }
        if (request.photoUrl() != null && !imageUrlPolicy.isValid(request.photoUrl())) {
            throw new AppException(ErrorCode.TRIP_STATUS_LOG_INVALID, "Đường dẫn ảnh minh chứng không hợp lệ");
        }

        if (status == TripLogStatus.ARRIVED_STOP) {
            requireArrivable(trip, stop);
            stop.setStatus(StopStatus.ARRIVED);
            stop.setActualArrival(reportedAt);
        } else {
            requireClearable(stop);
            stop.setStatus(StopStatus.CLEARED);
        }
        // Báo cáo mốc đầu tiên sau khi xuất phát đưa chuyến sang trạng thái đang trên đường.
        if (trip.getStatus() == TripStatus.DEPARTED) {
            TripStateMachine.requireTransition(trip.getStatus(), TripStatus.IN_TRANSIT);
            trip.setStatus(TripStatus.IN_TRANSIT);
        }
        Trip saved = tripRepository.saveAndFlush(trip);

        TripStatusLog log = statusLogRepository.save(statusLogMapper.toNewLog(saved, stop, reporter, onBehalf, reportedAt, request));
        return statusLogMapper.toResponse(log);
    }

    // ===================== kiểm tra =====================

    /** Giờ báo cáo: không ở tương lai quá 5 phút, không quá 24 giờ trước, không trước giờ xuất phát thực tế hay giờ đến điểm dừng liên quan. */
    private static void validateReportedAt(Trip trip, TripStop stop, TripLogStatus status, Instant reportedAt, Instant now) {
        if (reportedAt.isAfter(now.plus(MAX_FUTURE_SKEW))) {
            throw new AppException(ErrorCode.TRIP_STATUS_LOG_INVALID, "Giờ báo cáo không được ở tương lai");
        }
        if (reportedAt.isBefore(now.minus(MAX_REPORT_AGE))) {
            throw new AppException(ErrorCode.TRIP_STATUS_LOG_INVALID, "Giờ báo cáo không được quá 24 giờ trước");
        }
        if (trip.getActualStart() != null && reportedAt.isBefore(trip.getActualStart())) {
            throw new AppException(ErrorCode.TRIP_STATUS_LOG_INVALID, "Giờ báo cáo không được trước giờ xuất phát thực tế của chuyến");
        }
        if (status == TripLogStatus.CUSTOMS_CLEARED && stop.getActualArrival() != null && reportedAt.isBefore(stop.getActualArrival())) {
            throw new AppException(ErrorCode.TRIP_STATUS_LOG_INVALID, "Giờ thông quan không được trước giờ đến điểm dừng");
        }
        if (status == TripLogStatus.ARRIVED_STOP) {
            Instant previousArrival = trip.getStops().stream()
                    .filter(s -> s.getSequenceNo() < stop.getSequenceNo())
                    .map(TripStop::getActualArrival)
                    .filter(Objects::nonNull)
                    .max(Comparator.naturalOrder())
                    .orElse(null);
            if (previousArrival != null && reportedAt.isBefore(previousArrival)) {
                throw new AppException(ErrorCode.TRIP_STATUS_LOG_INVALID,
                        "Giờ đến điểm dừng không được trước giờ đến điểm dừng trước đó");
            }
        }
    }

    /** Đến điểm dừng: điểm còn PENDING và mọi điểm dừng đứng trước đã được báo (khác PENDING). */
    private static void requireArrivable(Trip trip, TripStop stop) {
        switch (stop.getStatus()) {
            case ARRIVED, CLEARED -> throw new AppException(ErrorCode.TRIP_STATUS_LOG_DUPLICATE,
                    "Điểm dừng " + stop.getLocationName() + " đã được báo đến");
            case SKIPPED -> throw new AppException(ErrorCode.TRIP_STATUS_LOG_INVALID,
                    "Điểm dừng " + stop.getLocationName() + " đã bị bỏ qua");
            case PENDING -> {
                // tiếp tục kiểm tra thứ tự bên dưới
            }
        }
        trip.getStops().stream()
                .filter(s -> s.getSequenceNo() < stop.getSequenceNo() && s.getStatus() == StopStatus.PENDING)
                .min(Comparator.comparingInt(TripStop::getSequenceNo))
                .ifPresent(pending -> {
                    throw new AppException(ErrorCode.TRIP_STOP_OUT_OF_ORDER,
                            "Cần báo điểm dừng " + pending.getLocationName() + " (thứ tự " + pending.getSequenceNo() + ") trước");
                });
    }

    /** Thông quan: chỉ điểm dừng hải quan đã ARRIVED. */
    private static void requireClearable(TripStop stop) {
        if (stop.getStopType() != StopType.CUSTOMS) {
            throw new AppException(ErrorCode.TRIP_STATUS_LOG_INVALID, "CUSTOMS_CLEARED chỉ áp dụng cho điểm dừng hải quan (CUSTOMS)");
        }
        switch (stop.getStatus()) {
            case CLEARED -> throw new AppException(ErrorCode.TRIP_STATUS_LOG_DUPLICATE,
                    "Điểm dừng " + stop.getLocationName() + " đã thông quan");
            case PENDING, SKIPPED -> throw new AppException(ErrorCode.TRIP_STATUS_LOG_INVALID,
                    "Cần báo đã đến điểm dừng " + stop.getLocationName() + " trước khi báo thông quan");
            case ARRIVED -> {
                // hợp lệ
            }
        }
    }

    /** Người gọi phải là Tài xế / Escort đang được phân công trên chuyến; trả về chính User đó để ghi nhật ký. */
    private static User requireAssignedStaff(Trip trip, UUID userId) {
        return trip.getAssignments().stream()
                .map(TripAssignment::getUser)
                .filter(u -> u.getId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new AppException(ErrorCode.TRIP_NOT_ASSIGNED_STAFF));
    }

    /** Đơn READY (chuyến đầu tiên xuất phát) hoặc đã IN_TRANSIT (chuyến khác của cùng đơn đã xuất phát). */
    private static void requireOrderCanDepart(TransportOrder order) {
        if (order.getStatus() != OrderStatus.READY && order.getStatus() != OrderStatus.IN_TRANSIT) {
            throw new AppException(ErrorCode.TRIP_ORDER_NOT_READY);
        }
    }

    // ===================== hỗ trợ =====================

    /** Điểm dừng ORIGIN đầu tiên theo thứ tự; null nếu chuyến không có (không xảy ra với chuyến đã xác nhận). */
    private static TripStop findOriginStop(Trip trip) {
        return trip.getStops().stream()
                .filter(s -> s.getStopType() == StopType.ORIGIN)
                .min(Comparator.comparingInt(TripStop::getSequenceNo))
                .orElse(null);
    }

    /** Nhật ký do người thực hiện chuyến tự báo nên {@code manual=false} (khác với Coordinator chỉnh tay). */
    private static TripStatusLog departedLog(Trip trip, TripStop origin, User actor, Instant now) {
        TripStatusLog log = new TripStatusLog();
        log.setTrip(trip);
        log.setStop(origin);
        log.setStatus(TripLogStatus.DEPARTED);
        log.setReportedBy(actor);
        log.setReportedAt(now);
        if (origin != null) {
            log.setLatitude(origin.getLatitude());
            log.setLongitude(origin.getLongitude());
        }
        log.setManual(false);
        return log;
    }

    private void notifyDeparture(Trip trip, Instant now) {
        TransportOrder order = trip.getOrder();
        List<UUID> recipients = new ArrayList<>();
        if (order.getCoordinator() != null) {
            recipients.add(order.getCoordinator().getId());
        }
        if (order.getCustomer() != null && order.getCustomer().getUser() != null) {
            recipients.add(order.getCustomer().getUser().getId());
        }
        notificationService.notifyUsers(recipients, NotificationType.STATUS_UPDATE,
                "Chuyến " + trip.getSequenceNo() + " của đơn " + order.getOrderCode() + " đã xuất phát",
                "Chuyến khởi hành lúc " + now + ".", order.getId(), trip.getId());
    }
}
