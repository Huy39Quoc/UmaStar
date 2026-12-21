package umastar.service.impl;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.request.CreateIncidentRequest;
import umastar.dto.request.UpdateIncidentStatusRequest;
import umastar.dto.response.IncidentResponse;
import umastar.dto.response.PageResponse;
import umastar.entity.Horse;
import umastar.entity.Incident;
import umastar.entity.OrderHorse;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.User;
import umastar.enums.IncidentStatus;
import umastar.enums.IncidentType;
import umastar.enums.NotificationType;
import umastar.enums.Role;
import umastar.enums.Severity;
import umastar.enums.TripStatus;
import umastar.enums.UserStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.IncidentMapper;
import umastar.repository.IncidentRepository;
import umastar.repository.OrderHorseRepository;
import umastar.repository.TripRepository;
import umastar.repository.UserRepository;
import umastar.service.IncidentService;
import umastar.service.NotificationService;
import umastar.statemachine.IncidentStateMachine;
import umastar.storage.StoredImageUrlPolicy;
import umastar.util.PageableFactory;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class IncidentServiceImpl implements IncidentService {

    private static final Set<String> SORT_FIELDS = Set.of("reportedAt", "severity", "status", "incidentType");
    /** Loại do hệ thống tự phát hiện từ GPS nên người dùng không được tự báo. */
    private static final Set<IncidentType> AUTO_DETECTED = Set.of(IncidentType.ROUTE_DEVIATION, IncidentType.UNEXPECTED_STOP);
    private static final Set<Severity> SEVERE = Set.of(Severity.HIGH, Severity.CRITICAL);

    private final IncidentRepository incidentRepository;
    private final TripRepository tripRepository;
    private final OrderHorseRepository orderHorseRepository;
    private final UserRepository userRepository;
    private final IncidentMapper mapper;
    private final StoredImageUrlPolicy imageUrlPolicy;
    private final NotificationService notificationService;
    private final Clock clock;

    @Autowired
    public IncidentServiceImpl(IncidentRepository incidentRepository,
                               TripRepository tripRepository,
                               OrderHorseRepository orderHorseRepository,
                               UserRepository userRepository,
                               IncidentMapper mapper,
                               StoredImageUrlPolicy imageUrlPolicy,
                               NotificationService notificationService) {
        this(incidentRepository, tripRepository, orderHorseRepository, userRepository, mapper, imageUrlPolicy,
                notificationService, Clock.systemUTC());
    }

    IncidentServiceImpl(IncidentRepository incidentRepository,
                        TripRepository tripRepository,
                        OrderHorseRepository orderHorseRepository,
                        UserRepository userRepository,
                        IncidentMapper mapper,
                        StoredImageUrlPolicy imageUrlPolicy,
                        NotificationService notificationService,
                        Clock clock) {
        this.incidentRepository = incidentRepository;
        this.tripRepository = tripRepository;
        this.orderHorseRepository = orderHorseRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
        this.imageUrlPolicy = imageUrlPolicy;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    /** Thứ tự kiểm tra: chuyến → người báo → chuyến đang chạy → loại sự cố → ngựa → tọa độ → ảnh; chỉ ghi khi mọi kiểm tra qua. */
    @Override
    @Transactional
    public IncidentResponse reportIncident(UUID userId, Role role, UUID tripId, CreateIncidentRequest request) {
        Trip trip = tripRepository.findWithDetailsById(tripId).orElseThrow(() -> new AppException(ErrorCode.TRIP_NOT_FOUND));
        User reporter = resolveReporter(trip, userId, role);
        if (trip.getStatus() != TripStatus.DEPARTED && trip.getStatus() != TripStatus.IN_TRANSIT) {
            throw new AppException(ErrorCode.INCIDENT_TRIP_NOT_IN_PROGRESS);
        }
        if (AUTO_DETECTED.contains(request.incidentType())) {
            throw new AppException(ErrorCode.INCIDENT_INVALID,
                    "Loại sự cố " + request.incidentType() + " do hệ thống tự phát hiện từ GPS, không báo thủ công");
        }
        Horse horse = resolveHorse(trip.getOrder(), request);
        if ((request.latitude() == null) != (request.longitude() == null)) {
            throw new AppException(ErrorCode.INCIDENT_INVALID, "Vĩ độ và kinh độ phải đi cùng nhau");
        }
        if (request.photoUrl() != null && !imageUrlPolicy.isValid(request.photoUrl())) {
            throw new AppException(ErrorCode.INCIDENT_INVALID, "Đường dẫn ảnh sự cố không hợp lệ");
        }

        Double latitude = request.latitude() != null ? request.latitude() : trip.getCurrentLat();
        Double longitude = request.longitude() != null ? request.longitude() : trip.getCurrentLng();
        if ((latitude == null) != (longitude == null)) {
            latitude = null;
            longitude = null;
        }
        Incident saved = incidentRepository.save(mapper.toNewIncident(trip, horse, reporter, clock.instant(), request, latitude, longitude));
        notifyReported(trip, saved, reporter);
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<IncidentResponse> listIncidents(UUID userId, Role role, IncidentStatus status, IncidentType type,
                                                        Severity severity, UUID tripId, UUID orderId,
                                                        Integer page, Integer size, String sort) {
        Pageable pageable = PageableFactory.of(page, size, sort, SORT_FIELDS, Sort.by(Sort.Direction.DESC, "reportedAt"));
        Specification<Incident> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role == Role.FLEET_COORDINATOR) {
                predicates.add(cb.equal(root.get("trip").get("order").get("coordinator").get("id"), userId));
            } else if (role == Role.DRIVER || role == Role.ESCORT) {
                Subquery<Long> assigned = query.subquery(Long.class);
                Root<TripAssignment> a = assigned.from(TripAssignment.class);
                assigned.select(cb.literal(1L)).where(
                        cb.equal(a.get("trip"), root.get("trip")),
                        cb.equal(a.get("user").get("id"), userId));
                predicates.add(cb.exists(assigned));
            } else if (role != Role.LOGISTICS_MANAGER) {
                throw new AppException(ErrorCode.FORBIDDEN);
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("incidentType"), type));
            }
            if (severity != null) {
                predicates.add(cb.equal(root.get("severity"), severity));
            }
            if (tripId != null) {
                predicates.add(cb.equal(root.get("trip").get("id"), tripId));
            }
            if (orderId != null) {
                predicates.add(cb.equal(root.get("trip").get("order").get("id"), orderId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return PageResponse.from(incidentRepository.findAll(spec, pageable), mapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public IncidentResponse getIncident(UUID userId, Role role, UUID incidentId) {
        Incident incident = incidentRepository.findWithDetailsById(incidentId)
                .orElseThrow(() -> new AppException(ErrorCode.INCIDENT_NOT_FOUND));
        if (role != Role.LOGISTICS_MANAGER && role != Role.FLEET_COORDINATOR && role != Role.DRIVER && role != Role.ESCORT) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
        TripAccess.requireCanView(incident.getTrip(), userId, role);
        return mapper.toResponse(incident);
    }

    /** Thứ tự kiểm tra: sự cố → quyền (Manager hoặc Coordinator phụ trách) → đồ thị trạng thái → ghi chú xử lý; chỉ ghi khi mọi kiểm tra qua. */
    @Override
    @Transactional
    public IncidentResponse updateStatus(UUID userId, Role role, UUID incidentId, UpdateIncidentStatusRequest request) {
        // Khóa dòng sự cố trước khi đọc trạng thái để hai lần đổi trạng thái đồng thời không ghi đè nhau.
        incidentRepository.lockById(incidentId).orElseThrow(() -> new AppException(ErrorCode.INCIDENT_NOT_FOUND));
        Incident incident = incidentRepository.findWithDetailsById(incidentId)
                .orElseThrow(() -> new AppException(ErrorCode.INCIDENT_NOT_FOUND));
        Trip trip = incident.getTrip();
        if (role == Role.FLEET_COORDINATOR) {
            TripServiceImpl.requireAssignedCoordinator(trip.getOrder(), userId);
        } else if (role != Role.LOGISTICS_MANAGER) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
        IncidentStateMachine.requireTransition(incident.getStatus(), request.status());
        if (request.status() == IncidentStatus.RESOLVED && request.resolutionNote() == null) {
            throw new AppException(ErrorCode.INCIDENT_RESOLUTION_REQUIRED);
        }

        incident.setStatus(request.status());
        if (request.status() == IncidentStatus.RESOLVED) {
            Instant now = clock.instant();
            incident.setResolvedBy(userRepository.getReferenceById(userId));
            incident.setResolvedAt(now);
            incident.setResolutionNote(request.resolutionNote());
        }
        Incident saved = incidentRepository.saveAndFlush(incident);
        notifyStatusChange(trip, saved, userId);
        return mapper.toResponse(saved);
    }

    // ===================== kiểm tra =====================

    /** Tài xế / Escort phải được phân công; Coordinator phải phụ trách đơn (người báo là chính Coordinator đó). */
    private static User resolveReporter(Trip trip, UUID userId, Role role) {
        if (role == Role.FLEET_COORDINATOR) {
            TripServiceImpl.requireAssignedCoordinator(trip.getOrder(), userId);
            return trip.getOrder().getCoordinator();
        }
        return TripExecutionServiceImpl.requireAssignedStaff(trip, userId);
    }

    /** HORSE_MEDICAL bắt buộc có ngựa; ngựa được chọn (mọi loại) phải thuộc đơn của chuyến. */
    private Horse resolveHorse(TransportOrder order, CreateIncidentRequest request) {
        if (request.horseId() == null) {
            if (request.incidentType() == IncidentType.HORSE_MEDICAL) {
                throw new AppException(ErrorCode.INCIDENT_INVALID, "Sự cố y tế của ngựa (HORSE_MEDICAL) bắt buộc chọn ngựa");
            }
            return null;
        }
        return orderHorseRepository.findByOrderId(order.getId()).stream()
                .map(OrderHorse::getHorse)
                .filter(h -> h.getId().equals(request.horseId()))
                .findFirst()
                .orElseThrow(() -> new AppException(ErrorCode.TRIP_HORSE_NOT_IN_ORDER));
    }

    // ===================== thông báo =====================

    /** Coordinator phụ trách + mọi Manager đang hoạt động; HIGH/CRITICAL báo cả Customer. Người báo không tự nhận thông báo. */
    private void notifyReported(Trip trip, Incident incident, User reporter) {
        TransportOrder order = trip.getOrder();
        List<UUID> recipients = new ArrayList<>();
        if (order.getCoordinator() != null) {
            recipients.add(order.getCoordinator().getId());
        }
        recipients.addAll(userRepository.findIdsByRoleAndStatus(Role.LOGISTICS_MANAGER, UserStatus.ACTIVE));
        if (SEVERE.contains(incident.getSeverity())) {
            addCustomer(recipients, order);
        }
        recipients.removeIf(reporter.getId()::equals);
        notificationService.notifyUsers(recipients, NotificationType.INCIDENT_ALERT,
                "Sự cố " + incident.getIncidentType() + " (" + incident.getSeverity() + "): chuyến " + trip.getSequenceNo()
                        + " của đơn " + order.getOrderCode(),
                incident.getDescription(), order.getId(), trip.getId());
    }

    private void notifyStatusChange(Trip trip, Incident incident, UUID actorId) {
        TransportOrder order = trip.getOrder();
        List<UUID> recipients = new ArrayList<>();
        recipients.add(incident.getReportedBy().getId());
        if (incident.getStatus() == IncidentStatus.RESOLVED && SEVERE.contains(incident.getSeverity())) {
            addCustomer(recipients, order);
        }
        recipients.removeIf(actorId::equals);
        String message = incident.getStatus() == IncidentStatus.RESOLVED
                ? "Ghi chú xử lý: " + incident.getResolutionNote()
                : "Sự cố đang được xử lý.";
        notificationService.notifyUsers(recipients, NotificationType.INCIDENT_ALERT,
                "Sự cố " + incident.getIncidentType() + " chuyến " + trip.getSequenceNo() + " của đơn " + order.getOrderCode()
                        + " chuyển sang " + incident.getStatus(),
                message, order.getId(), trip.getId());
    }

    private static void addCustomer(List<UUID> recipients, TransportOrder order) {
        if (order.getCustomer() != null && order.getCustomer().getUser() != null) {
            recipients.add(order.getCustomer().getUser().getId());
        }
    }
}
