package umastar.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.request.CreateTripAssignmentRequest;
import umastar.dto.response.TripAssignmentResponse;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.User;
import umastar.enums.AssignmentRole;
import umastar.enums.NotificationType;
import umastar.enums.Role;
import umastar.enums.UserStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.TripAssignmentMapper;
import umastar.repository.TripAssignmentRepository;
import umastar.repository.TripRepository;
import umastar.repository.UserRepository;
import umastar.service.NotificationService;
import umastar.service.TripAssignmentService;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class TripAssignmentServiceImpl implements TripAssignmentService {

    private final TripRepository tripRepository;
    private final TripAssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final TripAssignmentMapper assignmentMapper;
    private final NotificationService notificationService;
    private final Clock clock;

    @Autowired
    public TripAssignmentServiceImpl(TripRepository tripRepository,
                                     TripAssignmentRepository assignmentRepository,
                                     UserRepository userRepository,
                                     TripAssignmentMapper assignmentMapper,
                                     NotificationService notificationService) {
        this(tripRepository, assignmentRepository, userRepository, assignmentMapper, notificationService, Clock.systemUTC());
    }

    TripAssignmentServiceImpl(TripRepository tripRepository,
                              TripAssignmentRepository assignmentRepository,
                              UserRepository userRepository,
                              TripAssignmentMapper assignmentMapper,
                              NotificationService notificationService,
                              Clock clock) {
        this.tripRepository = tripRepository;
        this.assignmentRepository = assignmentRepository;
        this.userRepository = userRepository;
        this.assignmentMapper = assignmentMapper;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    /** Thứ tự kiểm tra: chuyến → đúng Coordinator → chuyến còn PLANNED → người được chọn → trùng phân công → trùng lịch; mọi kiểm tra chạy trước khi ghi. */
    @Override
    @Transactional
    public List<TripAssignmentResponse> addAssignment(UUID coordinatorId, UUID tripId, CreateTripAssignmentRequest request) {
        Trip trip = findEditableTrip(coordinatorId, tripId);
        User assignee = requireAssignableUser(request);
        requireNotAlreadyAssigned(trip, assignee, request.assignmentRole());
        requireNoScheduleConflict(trip, assignee);

        // Coordinator đã được xác thực chính là người phụ trách đơn nên dùng luôn entity đã nạp, không phát sinh truy vấn thêm.
        User coordinator = trip.getOrder().getCoordinator();
        TripAssignment assignment = assignmentMapper.toNewAssignment(trip, assignee, request.assignmentRole(), coordinator, clock.instant());
        trip.getAssignments().add(assignment);
        TripServiceImpl.clearConfirmation(trip);
        Trip saved = tripRepository.saveAndFlush(trip);
        return toResponses(saved);
    }

    @Override
    @Transactional
    public List<TripAssignmentResponse> deleteAssignment(UUID coordinatorId, UUID tripId, UUID assignmentId) {
        Trip trip = findEditableTrip(coordinatorId, tripId);
        TripAssignment assignment = trip.getAssignments().stream()
                .filter(a -> assignmentId.equals(a.getId()))
                .findFirst()
                .orElseThrow(() -> new AppException(ErrorCode.TRIP_ASSIGNMENT_NOT_FOUND));

        boolean wasConfirmed = trip.isConfirmed();
        UUID removedUserId = assignment.getUser().getId();
        trip.getAssignments().remove(assignment);
        TripServiceImpl.clearConfirmation(trip);
        Trip saved = tripRepository.saveAndFlush(trip);

        if (wasConfirmed) {
            notificationService.notify(removedUserId, NotificationType.ORDER_UPDATE,
                    "Bạn không còn được phân công chuyến " + saved.getSequenceNo() + " của đơn " + saved.getOrder().getOrderCode(),
                    "Điều phối viên đã gỡ bạn khỏi chuyến này.", saved.getOrder().getId(), saved.getId());
        }
        return toResponses(saved);
    }

    // ===================== kiểm tra =====================

    private Trip findEditableTrip(UUID coordinatorId, UUID tripId) {
        Trip trip = tripRepository.findWithDetailsById(tripId).orElseThrow(() -> new AppException(ErrorCode.TRIP_NOT_FOUND));
        TripServiceImpl.requireAssignedCoordinator(trip.getOrder(), coordinatorId);
        TripServiceImpl.requirePlannedTrip(trip);
        return trip;
    }

    /** Người dùng phải tồn tại, đang ACTIVE và có tài khoản đúng vai trò phân công. */
    private User requireAssignableUser(CreateTripAssignmentRequest request) {
        User user = userRepository.findById(request.userId()).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        Role expectedRole = requiredAccountRole(request.assignmentRole());
        if (user.getRole() != expectedRole || user.getStatus() != UserStatus.ACTIVE) {
            throw new AppException(ErrorCode.TRIP_ASSIGNEE_INVALID,
                    "Vai trò " + request.assignmentRole() + " phải là tài khoản " + expectedRole + " đang hoạt động");
        }
        return user;
    }

    /** Vai trò tài khoản cần có để nhận một vai trò phân công. */
    static Role requiredAccountRole(AssignmentRole assignmentRole) {
        return switch (assignmentRole) {
            case DRIVER -> Role.DRIVER;
            case ESCORT -> Role.ESCORT;
        };
    }

    private static void requireNotAlreadyAssigned(Trip trip, User assignee, AssignmentRole role) {
        boolean duplicated = trip.getAssignments().stream()
                .anyMatch(a -> a.getUser().getId().equals(assignee.getId()) && a.getAssignmentRole() == role);
        if (duplicated) {
            throw new AppException(ErrorCode.TRIP_ASSIGNEE_ALREADY_ASSIGNED);
        }
    }

    /** Một người không thể ở hai chuyến còn hoạt động trùng thời gian (kể cả chạm mốc, giống kiểm tra phương tiện). */
    private void requireNoScheduleConflict(Trip trip, User assignee) {
        boolean overlapping = assignmentRepository.existsUserAssignmentOverlapping(assignee.getId(), trip.getId(),
                TripServiceImpl.ACTIVE_TRIP_STATUSES, trip.getPlannedStart(), trip.getPlannedEnd());
        if (overlapping) {
            throw new AppException(ErrorCode.TRIP_ASSIGNEE_SCHEDULE_CONFLICT);
        }
    }

    // ===================== response =====================

    private List<TripAssignmentResponse> toResponses(Trip trip) {
        return trip.getAssignments().stream()
                .sorted(Comparator.comparing(TripAssignment::getAssignmentRole)
                        .thenComparing(TripAssignment::getAssignedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(assignmentMapper::toAssignmentResponse)
                .toList();
    }
}
