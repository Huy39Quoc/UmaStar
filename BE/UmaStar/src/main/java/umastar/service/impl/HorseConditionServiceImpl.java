package umastar.service.impl;

import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.request.CreateHorseConditionRequest;
import umastar.dto.response.HorseConditionResponse;
import umastar.dto.response.PageResponse;
import umastar.entity.Horse;
import umastar.entity.HorseConditionLog;
import umastar.entity.OrderHorse;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.User;
import umastar.enums.HorseCondition;
import umastar.enums.HorseConditionStage;
import umastar.enums.NotificationType;
import umastar.enums.Role;
import umastar.enums.TripStatus;
import umastar.enums.UserStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.HorseConditionMapper;
import umastar.repository.HorseConditionLogRepository;
import umastar.repository.OrderHorseRepository;
import umastar.repository.TripRepository;
import umastar.repository.UserRepository;
import umastar.service.HorseConditionService;
import umastar.service.NotificationService;
import umastar.storage.StoredImageUrlPolicy;
import umastar.util.PageableFactory;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class HorseConditionServiceImpl implements HorseConditionService {

    private static final Set<String> SORT_FIELDS = Set.of("recordedAt", "stage", "condition");
    private static final Set<HorseCondition> NOTE_REQUIRED = Set.of(
            HorseCondition.NOT_EATING, HorseCondition.STRESSED, HorseCondition.CLIMATE_CHANGE);

    private final TripRepository tripRepository;
    private final OrderHorseRepository orderHorseRepository;
    private final HorseConditionLogRepository logRepository;
    private final UserRepository userRepository;
    private final HorseConditionMapper mapper;
    private final StoredImageUrlPolicy imageUrlPolicy;
    private final NotificationService notificationService;
    private final Clock clock;

    @Autowired
    public HorseConditionServiceImpl(TripRepository tripRepository,
                                     OrderHorseRepository orderHorseRepository,
                                     HorseConditionLogRepository logRepository,
                                     UserRepository userRepository,
                                     HorseConditionMapper mapper,
                                     StoredImageUrlPolicy imageUrlPolicy,
                                     NotificationService notificationService) {
        this(tripRepository, orderHorseRepository, logRepository, userRepository, mapper, imageUrlPolicy,
                notificationService, Clock.systemUTC());
    }

    HorseConditionServiceImpl(TripRepository tripRepository,
                              OrderHorseRepository orderHorseRepository,
                              HorseConditionLogRepository logRepository,
                              UserRepository userRepository,
                              HorseConditionMapper mapper,
                              StoredImageUrlPolicy imageUrlPolicy,
                              NotificationService notificationService,
                              Clock clock) {
        this.tripRepository = tripRepository;
        this.orderHorseRepository = orderHorseRepository;
        this.logRepository = logRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
        this.imageUrlPolicy = imageUrlPolicy;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    /** Thứ tự kiểm tra: chuyến → người ghi được phân công → giai đoạn khớp trạng thái chuyến → ngựa thuộc đơn → ghi chú/ảnh; chỉ ghi khi mọi kiểm tra qua. */
    @Override
    @Transactional
    public HorseConditionResponse recordCondition(UUID userId, UUID tripId, CreateHorseConditionRequest request) {
        Trip trip = tripRepository.findWithDetailsById(tripId).orElseThrow(() -> new AppException(ErrorCode.TRIP_NOT_FOUND));
        User recorder = TripExecutionServiceImpl.requireAssignedStaff(trip, userId);
        requireStageAllowed(trip, request.stage());
        Horse horse = requireHorseInOrder(trip.getOrder(), request.horseId());
        if (NOTE_REQUIRED.contains(request.condition()) && request.note() == null) {
            throw new AppException(ErrorCode.HORSE_CONDITION_INVALID,
                    "Tình trạng " + request.condition() + " bắt buộc phải có ghi chú");
        }
        for (String url : request.photoUrls()) {
            if (!imageUrlPolicy.isValid(url)) {
                throw new AppException(ErrorCode.HORSE_CONDITION_INVALID, "Đường dẫn ảnh tình trạng ngựa không hợp lệ");
            }
        }

        HorseConditionLog saved = logRepository.save(mapper.toNewLog(trip, horse, recorder, clock.instant(), request));
        if (saved.getCondition() != HorseCondition.STABLE) {
            notifyAbnormal(trip, horse, saved);
        }
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<HorseConditionResponse> listConditions(UUID userId, Role role, UUID tripId, UUID horseId,
                                                               HorseConditionStage stage, Integer page, Integer size, String sort) {
        Trip trip = tripRepository.findWithDetailsById(tripId).orElseThrow(() -> new AppException(ErrorCode.TRIP_NOT_FOUND));
        TripAccess.requireCanView(trip, userId, role);

        Pageable pageable = PageableFactory.of(page, size, sort, SORT_FIELDS, Sort.by(Sort.Direction.DESC, "recordedAt"));
        Specification<HorseConditionLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("trip").get("id"), tripId));
            if (horseId != null) {
                predicates.add(cb.equal(root.get("horse").get("id"), horseId));
            }
            if (stage != null) {
                predicates.add(cb.equal(root.get("stage"), stage));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return PageResponse.from(logRepository.findAll(spec, pageable), mapper::toResponse);
    }

    // ===================== kiểm tra =====================

    /** PRE_DEPARTURE khi chuyến PLANNED/DEPARTED; IN_TRANSIT và ON_ARRIVAL khi chuyến DEPARTED/IN_TRANSIT. Chuyến đã giao hoặc đã hủy không ghi thêm. */
    private static void requireStageAllowed(Trip trip, HorseConditionStage stage) {
        TripStatus status = trip.getStatus();
        boolean allowed = switch (stage) {
            case PRE_DEPARTURE -> status == TripStatus.PLANNED || status == TripStatus.DEPARTED;
            case IN_TRANSIT, ON_ARRIVAL -> status == TripStatus.DEPARTED || status == TripStatus.IN_TRANSIT;
        };
        if (!allowed) {
            throw new AppException(ErrorCode.HORSE_CONDITION_STAGE_INVALID,
                    "Không ghi được giai đoạn " + stage + " khi chuyến đang ở trạng thái " + status);
        }
    }

    private Horse requireHorseInOrder(TransportOrder order, UUID horseId) {
        return orderHorseRepository.findByOrderId(order.getId()).stream()
                .map(OrderHorse::getHorse)
                .filter(h -> h.getId().equals(horseId))
                .findFirst()
                .orElseThrow(() -> new AppException(ErrorCode.TRIP_HORSE_NOT_IN_ORDER));
    }

    // ===================== thông báo =====================

    private void notifyAbnormal(Trip trip, Horse horse, HorseConditionLog log) {
        TransportOrder order = trip.getOrder();
        List<UUID> recipients = new ArrayList<>();
        if (order.getCoordinator() != null) {
            recipients.add(order.getCoordinator().getId());
        }
        recipients.addAll(userRepository.findIdsByRoleAndStatus(Role.LOGISTICS_MANAGER, UserStatus.ACTIVE));
        notificationService.notifyUsers(recipients, NotificationType.INCIDENT_ALERT,
                "Ngựa " + horse.getName() + " có dấu hiệu bất thường: chuyến " + trip.getSequenceNo()
                        + " của đơn " + order.getOrderCode(),
                "Tình trạng: " + log.getCondition() + (log.getNote() == null ? "" : ". Ghi chú: " + log.getNote()),
                order.getId(), trip.getId());
    }
}
