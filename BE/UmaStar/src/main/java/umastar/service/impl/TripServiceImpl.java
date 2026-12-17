package umastar.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.request.CancelTripRequest;
import umastar.dto.request.CreateTripRequest;
import umastar.dto.response.TripResponse;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.User;
import umastar.entity.Vehicle;
import umastar.enums.AssignmentRole;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.enums.StopType;
import umastar.enums.TransportType;
import umastar.enums.TripStatus;
import umastar.enums.UserStatus;
import umastar.enums.VehicleStatus;
import umastar.enums.VehicleType;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.TripMapper;
import umastar.repository.TransportOrderRepository;
import umastar.repository.TripAssignmentRepository;
import umastar.repository.TripRepository;
import umastar.repository.UserRepository;
import umastar.repository.VehicleRepository;
import umastar.service.NotificationService;
import umastar.service.TripService;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class TripServiceImpl implements TripService {

    /** Chuyến còn chiếm phương tiện: chưa giao xong và chưa hủy. */
    static final Set<TripStatus> ACTIVE_TRIP_STATUSES = EnumSet.of(TripStatus.PLANNED, TripStatus.DEPARTED, TripStatus.IN_TRANSIT);

    /** Trạng thái đơn còn cho phép lập hoặc sửa chuyến. */
    static final Set<OrderStatus> PLANNABLE_ORDER_STATUSES = EnumSet.of(OrderStatus.APPROVED, OrderStatus.DOC_PROCESSING, OrderStatus.READY);

    private final TripRepository tripRepository;
    private final TripAssignmentRepository assignmentRepository;
    private final TransportOrderRepository orderRepository;
    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final TripMapper tripMapper;
    private final NotificationService notificationService;
    private final Clock clock;

    @Autowired
    public TripServiceImpl(TripRepository tripRepository,
                           TripAssignmentRepository assignmentRepository,
                           TransportOrderRepository orderRepository,
                           VehicleRepository vehicleRepository,
                           UserRepository userRepository,
                           TripMapper tripMapper,
                           NotificationService notificationService) {
        this(tripRepository, assignmentRepository, orderRepository, vehicleRepository, userRepository, tripMapper,
                notificationService, Clock.systemUTC());
    }

    TripServiceImpl(TripRepository tripRepository,
                    TripAssignmentRepository assignmentRepository,
                    TransportOrderRepository orderRepository,
                    VehicleRepository vehicleRepository,
                    UserRepository userRepository,
                    TripMapper tripMapper,
                    NotificationService notificationService,
                    Clock clock) {
        this.tripRepository = tripRepository;
        this.assignmentRepository = assignmentRepository;
        this.orderRepository = orderRepository;
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
        this.tripMapper = tripMapper;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    /** Thứ tự kiểm tra: đơn → đúng Coordinator → đơn còn lập chuyến được → lịch → phương tiện; mọi kiểm tra chạy trước khi ghi dữ liệu. */
    @Override
    @Transactional
    public TripResponse createTrip(UUID coordinatorId, UUID orderId, CreateTripRequest request) {
        TransportOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));
        requireAssignedCoordinator(order, coordinatorId);
        requirePlannableOrder(order);
        validateSchedule(request);
        Vehicle vehicle = requireUsableVehicle(request, order, null);

        int sequenceNo = tripRepository.findMaxSequenceNoByOrderId(orderId) + 1;
        Trip trip = tripMapper.toNewTrip(request, order, vehicle, sequenceNo, userRepository.getReferenceById(coordinatorId));
        return tripMapper.toTripResponse(tripRepository.saveAndFlush(trip));
    }

    @Override
    @Transactional
    public TripResponse updateTrip(UUID coordinatorId, UUID tripId, CreateTripRequest request) {
        Trip trip = findTrip(tripId);
        requireAssignedCoordinator(trip.getOrder(), coordinatorId);
        requirePlannedTrip(trip);
        requirePlannableOrder(trip.getOrder());
        validateSchedule(request);
        requireStopsWithinSchedule(trip, request);
        requireAssigneesAvailableForSchedule(trip, request);
        Vehicle vehicle = requireUsableVehicle(request, trip.getOrder(), tripId);

        tripMapper.applySchedule(trip, request, vehicle);
        clearConfirmation(trip);
        return tripMapper.toTripResponse(tripRepository.saveAndFlush(trip));
    }

    /** Thứ tự kiểm tra: chuyến → đúng Coordinator → còn PLANNED → đơn còn lập kế hoạch → chưa xác nhận → đủ điều kiện (gom mọi điểm thiếu vào một lỗi). */
    @Override
    @Transactional
    public TripResponse confirmTrip(UUID coordinatorId, UUID tripId) {
        Trip trip = findTrip(tripId);
        requireAssignedCoordinator(trip.getOrder(), coordinatorId);
        requirePlannedTrip(trip);
        requirePlannableOrder(trip.getOrder());
        if (trip.isConfirmed()) {
            throw new AppException(ErrorCode.TRIP_ALREADY_CONFIRMED);
        }
        Instant now = clock.instant();
        List<String> problems = confirmationProblems(trip, now);
        if (!problems.isEmpty()) {
            throw new AppException(ErrorCode.TRIP_NOT_CONFIRMABLE, "Kế hoạch chuyến chưa đủ điều kiện xác nhận: " + String.join("; ", problems));
        }

        trip.setConfirmed(true);
        trip.setConfirmedAt(now);
        Trip saved = tripRepository.saveAndFlush(trip);

        List<UUID> assignees = saved.getAssignments().stream().map(TripAssignment::getUser).map(u -> u.getId()).distinct().toList();
        notificationService.notifyUsers(assignees, NotificationType.ORDER_UPDATE,
                "Bạn được phân công chuyến " + saved.getSequenceNo() + " của đơn " + saved.getOrder().getOrderCode(),
                "Kế hoạch chuyến đã được xác nhận. Xuất phát dự kiến: " + saved.getPlannedStart() + ".",
                saved.getOrder().getId(), saved.getId());
        return tripMapper.toTripResponse(saved);
    }

    /** Mọi điều kiện còn thiếu để xác nhận chuyến; danh sách rỗng nghĩa là xác nhận được. */
    static List<String> confirmationProblems(Trip trip, Instant now) {
        List<String> problems = new ArrayList<>();
        if (trip.getPlannedStart() == null || trip.getPlannedStart().isBefore(now)) {
            problems.add("giờ xuất phát dự kiến đã ở quá khứ, hãy sửa lịch chuyến");
        }
        Vehicle vehicle = trip.getVehicle();
        if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
            problems.add("phương tiện " + vehicle.getCodeOrPlate() + " hiện không sẵn sàng");
        }
        if (vehicle.getCapacityHorses() < trip.getOrder().getHorseCount()) {
            problems.add("phương tiện " + vehicle.getCodeOrPlate() + " không còn đủ sức chứa cho "
                    + trip.getOrder().getHorseCount() + " ngựa");
        }

        boolean hasOrigin = trip.getStops().stream().anyMatch(s -> s.getStopType() == StopType.ORIGIN);
        boolean hasDestination = trip.getStops().stream().anyMatch(s -> s.getStopType() == StopType.DESTINATION);
        if (!hasOrigin) {
            problems.add("thiếu điểm xuất phát (ORIGIN)");
        }
        if (!hasDestination) {
            problems.add("thiếu điểm đến (DESTINATION)");
        }
        if (trip.getOrder().getTransportType() == TransportType.INTERNATIONAL
                && trip.getStops().stream().noneMatch(s -> s.getStopType() == StopType.CUSTOMS)) {
            problems.add("đơn quốc tế cần ít nhất một điểm dừng hải quan (CUSTOMS)");
        }

        boolean hasEscort = trip.getAssignments().stream().anyMatch(a -> a.getAssignmentRole() == AssignmentRole.ESCORT);
        boolean hasDriver = trip.getAssignments().stream().anyMatch(a -> a.getAssignmentRole() == AssignmentRole.DRIVER);
        if (!hasEscort) {
            problems.add("cần ít nhất một nhân viên đi kèm (ESCORT)");
        }
        if (!hasDriver && vehicle.getVehicleType() != VehicleType.AIR_STALL) {
            problems.add("chuyến đường bộ cần ít nhất một tài xế (DRIVER)");
        }
        trip.getAssignments().stream()
                .map(TripAssignment::getUser)
                .filter(u -> u.getStatus() != UserStatus.ACTIVE)
                .map(User::getFullName)
                .distinct()
                .forEach(name -> problems.add("người được phân công " + name + " không còn hoạt động"));
        return problems;
    }

    @Override
    @Transactional
    public TripResponse cancelTrip(UUID coordinatorId, UUID tripId, CancelTripRequest request) {
        Trip trip = findTrip(tripId);
        requireAssignedCoordinator(trip.getOrder(), coordinatorId);
        requirePlannedTrip(trip);

        trip.setStatus(TripStatus.CANCELLED);
        trip.setCancelReason(request.reason());
        trip.setCancelledBy(userRepository.getReferenceById(coordinatorId));
        trip.setCancelledAt(clock.instant());
        Trip saved = tripRepository.saveAndFlush(trip);

        List<UUID> assignees = saved.getAssignments().stream().map(TripAssignment::getUser).map(u -> u.getId()).distinct().toList();
        notificationService.notifyUsers(assignees, NotificationType.ORDER_UPDATE,
                "Chuyến " + saved.getSequenceNo() + " của đơn " + saved.getOrder().getOrderCode() + " đã bị hủy",
                "Lý do: " + request.reason(), saved.getOrder().getId(), saved.getId());
        return tripMapper.toTripResponse(saved);
    }

    private Trip findTrip(UUID tripId) {
        return tripRepository.findWithDetailsById(tripId).orElseThrow(() -> new AppException(ErrorCode.TRIP_NOT_FOUND));
    }

    /** Chỉ Coordinator được gán cho đơn mới lập kế hoạch chuyến cho đơn đó. */
    static void requireAssignedCoordinator(TransportOrder order, UUID coordinatorId) {
        if (order.getCoordinator() == null || !order.getCoordinator().getId().equals(coordinatorId)) {
            throw new AppException(ErrorCode.TRIP_NOT_ASSIGNED_COORDINATOR);
        }
    }

    private static void requirePlannableOrder(TransportOrder order) {
        if (!PLANNABLE_ORDER_STATUSES.contains(order.getStatus())) {
            throw new AppException(ErrorCode.TRIP_ORDER_NOT_PLANNABLE);
        }
    }

    static void requirePlannedTrip(Trip trip) {
        if (trip.getStatus() != TripStatus.PLANNED) {
            throw new AppException(ErrorCode.TRIP_NOT_EDITABLE);
        }
    }

    /** Hủy trạng thái đã xác nhận khi kế hoạch, điểm dừng hoặc phân công nhân sự của chuyến thay đổi. */
    static void clearConfirmation(Trip trip) {
        if (trip.isConfirmed()) {
            trip.setConfirmed(false);
            trip.setConfirmedAt(null);
        }
    }

    private void validateSchedule(CreateTripRequest request) {
        if (!request.plannedEnd().isAfter(request.plannedStart())) {
            throw new AppException(ErrorCode.TRIP_INVALID_SCHEDULE, "Thời gian đến phải sau thời gian xuất phát");
        }
        Instant now = clock.instant();
        if (request.plannedStart().isBefore(now)) {
            throw new AppException(ErrorCode.TRIP_INVALID_SCHEDULE, "Thời gian xuất phát không được ở quá khứ");
        }
    }

    /** Đổi lịch chuyến không được làm điểm dừng đã có rơi ra ngoài khoảng thời gian mới. */
    private static void requireStopsWithinSchedule(Trip trip, CreateTripRequest request) {
        boolean outside = trip.getStops().stream().anyMatch(stop ->
                (stop.getPlannedArrival() != null
                        && (stop.getPlannedArrival().isBefore(request.plannedStart())
                        || stop.getPlannedArrival().isAfter(request.plannedEnd())))
                || (stop.getPlannedDeparture() != null && stop.getPlannedDeparture().isAfter(request.plannedEnd())));
        if (outside) {
            throw new AppException(ErrorCode.TRIP_INVALID_SCHEDULE,
                    "Lịch mới làm một số điểm dừng nằm ngoài khoảng thời gian của chuyến, hãy chỉnh điểm dừng trước");
        }
    }

    /** Phương tiện phải tồn tại, AVAILABLE, đủ chỗ cho số ngựa của đơn và không trùng lịch chuyến đang hoạt động khác. */
    private Vehicle requireUsableVehicle(CreateTripRequest request, TransportOrder order, UUID excludeTripId) {
        Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
                .orElseThrow(() -> new AppException(ErrorCode.VEHICLE_NOT_FOUND));
        if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
            throw new AppException(ErrorCode.TRIP_VEHICLE_UNAVAILABLE);
        }
        if (vehicle.getCapacityHorses() < order.getHorseCount()) {
            throw new AppException(ErrorCode.TRIP_VEHICLE_CAPACITY_EXCEEDED,
                    "Phương tiện chỉ chở được " + vehicle.getCapacityHorses() + " ngựa, đơn có " + order.getHorseCount() + " ngựa");
        }
        boolean overlapping = excludeTripId == null
                ? tripRepository.existsVehicleTripOverlapping(vehicle.getId(), ACTIVE_TRIP_STATUSES,
                        request.plannedStart(), request.plannedEnd())
                : tripRepository.existsVehicleTripOverlappingExcluding(vehicle.getId(), excludeTripId, ACTIVE_TRIP_STATUSES,
                        request.plannedStart(), request.plannedEnd());
        if (overlapping) {
            throw new AppException(ErrorCode.TRIP_VEHICLE_SCHEDULE_CONFLICT);
        }
        return vehicle;
    }

    /** Đổi lịch chuyến không được làm nhân sự đã phân công rơi vào trùng lịch với chuyến khác. */
    private void requireAssigneesAvailableForSchedule(Trip trip, CreateTripRequest request) {
        List<UUID> assigneeIds = trip.getAssignments().stream()
                .map(TripAssignment::getUser)
                .map(u -> u.getId())
                .distinct()
                .toList();
        for (UUID assigneeId : assigneeIds) {
            if (assignmentRepository.existsUserAssignmentOverlapping(assigneeId, trip.getId(),
                    ACTIVE_TRIP_STATUSES, request.plannedStart(), request.plannedEnd())) {
                throw new AppException(ErrorCode.TRIP_ASSIGNEE_SCHEDULE_CONFLICT,
                        "Lịch mới làm nhân sự đã phân công bị trùng với chuyến khác");
            }
        }
    }
}
