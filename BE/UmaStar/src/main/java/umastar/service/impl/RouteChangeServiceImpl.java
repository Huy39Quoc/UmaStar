package umastar.service.impl;

import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.request.CreateRouteChangeRequest;
import umastar.dto.request.DecideRouteChangeRequest;
import umastar.dto.response.PageResponse;
import umastar.dto.response.RouteChangeResponse;
import umastar.entity.Incident;
import umastar.entity.RouteChangeRequest;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.TripStop;
import umastar.entity.User;
import umastar.enums.ChangeRequestStatus;
import umastar.enums.IncidentStatus;
import umastar.enums.NotificationType;
import umastar.enums.Role;
import umastar.enums.StopType;
import umastar.enums.TripStatus;
import umastar.enums.UserStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.RouteChangeMapper;
import umastar.repository.IncidentRepository;
import umastar.repository.RouteChangeRequestRepository;
import umastar.repository.TripRepository;
import umastar.repository.UserRepository;
import umastar.service.NotificationService;
import umastar.service.RouteChangeService;
import umastar.util.PageableFactory;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class RouteChangeServiceImpl implements RouteChangeService {

    private static final Set<String> SORT_FIELDS = Set.of("createdAt", "status", "newEta");

    private final IncidentRepository incidentRepository;
    private final RouteChangeRequestRepository routeChangeRepository;
    private final TripRepository tripRepository;
    private final UserRepository userRepository;
    private final RouteChangeMapper mapper;
    private final NotificationService notificationService;
    private final Clock clock;

    @Autowired
    public RouteChangeServiceImpl(IncidentRepository incidentRepository,
                                  RouteChangeRequestRepository routeChangeRepository,
                                  TripRepository tripRepository,
                                  UserRepository userRepository,
                                  RouteChangeMapper mapper,
                                  NotificationService notificationService) {
        this(incidentRepository, routeChangeRepository, tripRepository, userRepository, mapper, notificationService,
                Clock.systemUTC());
    }

    RouteChangeServiceImpl(IncidentRepository incidentRepository,
                           RouteChangeRequestRepository routeChangeRepository,
                           TripRepository tripRepository,
                           UserRepository userRepository,
                           RouteChangeMapper mapper,
                           NotificationService notificationService,
                           Clock clock) {
        this.incidentRepository = incidentRepository;
        this.routeChangeRepository = routeChangeRepository;
        this.tripRepository = tripRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    /** Thứ tự kiểm tra: sự cố → Coordinator phụ trách → sự cố chưa đóng → khóa chuyến → chuyến đang chạy → ETA mới → chưa có yêu cầu chờ duyệt. */
    @Override
    @Transactional
    public RouteChangeResponse proposeRouteChange(UUID userId, UUID incidentId, CreateRouteChangeRequest request) {
        Incident incident = incidentRepository.findWithDetailsById(incidentId)
                .orElseThrow(() -> new AppException(ErrorCode.INCIDENT_NOT_FOUND));
        Trip trip = incident.getTrip();
        TransportOrder order = trip.getOrder();
        TripServiceImpl.requireAssignedCoordinator(order, userId);
        if (incident.getStatus() == IncidentStatus.RESOLVED) {
            throw new AppException(ErrorCode.ROUTE_CHANGE_INCIDENT_CLOSED);
        }
        // Khóa chuyến để hai đề xuất đồng thời không cùng vượt qua kiểm tra "chưa có yêu cầu PENDING".
        tripRepository.lockById(trip.getId());
        requireTripInProgress(trip);
        Instant now = clock.instant();
        if (!request.newEta().isAfter(now)) {
            throw new AppException(ErrorCode.ROUTE_CHANGE_INVALID, "Thời gian dự kiến đến mới phải ở tương lai");
        }
        if (routeChangeRepository.existsByTripIdAndStatus(trip.getId(), ChangeRequestStatus.PENDING)) {
            throw new AppException(ErrorCode.ROUTE_CHANGE_ALREADY_PENDING);
        }

        RouteChangeRequest saved = routeChangeRepository.save(
                mapper.toNewRequest(incident, trip, order.getCoordinator(), routeSummary(trip), request));
        notifyManagersOfRequest(trip, saved);
        return mapper.toResponse(saved);
    }

    /** Thứ tự kiểm tra: khóa yêu cầu → còn PENDING → chuyến đang chạy → ETA chưa qua; áp dụng chuyến + điểm đến + yêu cầu trong một giao dịch. */
    @Override
    @Transactional
    public RouteChangeResponse approve(UUID userId, UUID routeChangeId, DecideRouteChangeRequest request) {
        RouteChangeRequest change = routeChangeRepository.lockById(routeChangeId)
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_CHANGE_NOT_FOUND));
        requirePending(change);
        Trip trip = change.getTrip();
        requireTripInProgress(trip);
        Instant now = clock.instant();
        if (change.getNewEta() == null || !change.getNewEta().isAfter(now)) {
            throw new AppException(ErrorCode.ROUTE_CHANGE_INVALID,
                    "Thời gian dự kiến đến mới đã qua, cần đề xuất lại");
        }

        trip.setPlannedEnd(change.getNewEta());
        trip.getStops().stream()
                .filter(s -> s.getStopType() == StopType.DESTINATION)
                .max(Comparator.comparingInt(TripStop::getSequenceNo))
                .ifPresent(destination -> {
                    destination.setPlannedArrival(change.getNewEta());
                    if (destination.getPlannedDeparture() != null && destination.getPlannedDeparture().isBefore(change.getNewEta())) {
                        destination.setPlannedDeparture(change.getNewEta());
                    }
                });
        change.setStatus(ChangeRequestStatus.APPROVED);
        change.setApprovedBy(userRepository.getReferenceById(userId));
        change.setDecidedAt(now);
        change.setDecisionNote(request == null ? null : request.decisionNote());
        tripRepository.saveAndFlush(trip);
        RouteChangeRequest saved = routeChangeRepository.saveAndFlush(change);

        notifyApproved(trip, saved, userId);
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public RouteChangeResponse reject(UUID userId, UUID routeChangeId, DecideRouteChangeRequest request) {
        RouteChangeRequest change = routeChangeRepository.lockById(routeChangeId)
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_CHANGE_NOT_FOUND));
        requirePending(change);
        String note = request == null ? null : request.decisionNote();
        if (note == null) {
            throw new AppException(ErrorCode.ROUTE_CHANGE_DECISION_NOTE_REQUIRED);
        }

        change.setStatus(ChangeRequestStatus.REJECTED);
        change.setApprovedBy(userRepository.getReferenceById(userId));
        change.setDecidedAt(clock.instant());
        change.setDecisionNote(note);
        RouteChangeRequest saved = routeChangeRepository.saveAndFlush(change);

        Trip trip = saved.getTrip();
        notificationService.notify(saved.getRequestedBy().getId(), NotificationType.ROUTE_CHANGE,
                "Yêu cầu đổi lộ trình chuyến " + trip.getSequenceNo() + " của đơn " + trip.getOrder().getOrderCode() + " bị từ chối",
                "Lý do: " + note, trip.getOrder().getId(), trip.getId());
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RouteChangeResponse> listRouteChanges(UUID userId, Role role, ChangeRequestStatus status, UUID tripId,
                                                              UUID incidentId, Integer page, Integer size, String sort) {
        Pageable pageable = PageableFactory.of(page, size, sort, SORT_FIELDS, Sort.by(Sort.Direction.DESC, "createdAt"));
        Specification<RouteChangeRequest> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role == Role.FLEET_COORDINATOR) {
                predicates.add(cb.equal(root.get("trip").get("order").get("coordinator").get("id"), userId));
            } else if (role != Role.LOGISTICS_MANAGER) {
                throw new AppException(ErrorCode.FORBIDDEN);
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (tripId != null) {
                predicates.add(cb.equal(root.get("trip").get("id"), tripId));
            }
            if (incidentId != null) {
                predicates.add(cb.equal(root.get("incident").get("id"), incidentId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return PageResponse.from(routeChangeRepository.findAll(spec, pageable), mapper::toResponse);
    }

    // ===================== kiểm tra & hỗ trợ =====================

    private static void requirePending(RouteChangeRequest change) {
        if (change.getStatus() != ChangeRequestStatus.PENDING) {
            throw new AppException(ErrorCode.ROUTE_CHANGE_NOT_PENDING);
        }
    }

    private static void requireTripInProgress(Trip trip) {
        if (trip.getStatus() != TripStatus.DEPARTED && trip.getStatus() != TripStatus.IN_TRANSIT) {
            throw new AppException(ErrorCode.TRIP_NOT_IN_PROGRESS, "Chỉ đổi lộ trình cho chuyến đang chạy");
        }
    }

    /** Chụp lộ trình hiện tại: các điểm dừng theo thứ tự và giờ kết thúc dự kiến. */
    private static String routeSummary(Trip trip) {
        String stops = trip.getStops().stream()
                .sorted(Comparator.comparingInt(TripStop::getSequenceNo))
                .map(TripStop::getLocationName)
                .collect(Collectors.joining(" → "));
        String eta = trip.getPlannedEnd() == null ? "" : " (dự kiến kết thúc " + trip.getPlannedEnd() + ")";
        return stops + eta;
    }

    // ===================== thông báo =====================

    private void notifyManagersOfRequest(Trip trip, RouteChangeRequest request) {
        TransportOrder order = trip.getOrder();
        List<UUID> managers = userRepository.findIdsByRoleAndStatus(Role.LOGISTICS_MANAGER, UserStatus.ACTIVE);
        notificationService.notifyUsers(managers, NotificationType.ROUTE_CHANGE,
                "Đề xuất đổi lộ trình chờ duyệt: chuyến " + trip.getSequenceNo() + " của đơn " + order.getOrderCode(),
                "Lý do: " + request.getReason() + ". Chi phí phát sinh: " + request.getExtraCost() + ". ETA mới: " + request.getNewEta(),
                order.getId(), trip.getId());
    }

    /** Coordinator đề xuất, Customer và các Tài xế / Escort của chuyến; người duyệt không tự nhận thông báo. */
    private void notifyApproved(Trip trip, RouteChangeRequest change, UUID managerId) {
        TransportOrder order = trip.getOrder();
        List<UUID> recipients = new ArrayList<>();
        recipients.add(change.getRequestedBy().getId());
        if (order.getCustomer() != null && order.getCustomer().getUser() != null) {
            recipients.add(order.getCustomer().getUser().getId());
        }
        for (TripAssignment a : trip.getAssignments()) {
            User u = a.getUser();
            if (u != null) {
                recipients.add(u.getId());
            }
        }
        recipients.removeIf(managerId::equals);
        notificationService.notifyUsers(recipients, NotificationType.ROUTE_CHANGE,
                "Lộ trình chuyến " + trip.getSequenceNo() + " của đơn " + order.getOrderCode() + " đã được đổi",
                "Lộ trình mới: " + change.getNewRouteSummary() + ". ETA mới: " + change.getNewEta()
                        + ". Chi phí phát sinh đã duyệt: " + change.getExtraCost(),
                order.getId(), trip.getId());
    }
}
