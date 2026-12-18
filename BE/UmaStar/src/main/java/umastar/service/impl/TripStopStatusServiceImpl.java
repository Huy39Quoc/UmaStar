package umastar.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.request.AdjustStopStatusRequest;
import umastar.dto.response.TripStatusLogResponse;
import umastar.entity.Trip;
import umastar.entity.TripStatusLog;
import umastar.entity.TripStop;
import umastar.enums.StopStatus;
import umastar.enums.StopType;
import umastar.enums.TripLogStatus;
import umastar.enums.TripStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.TripStatusLogMapper;
import umastar.repository.TripRepository;
import umastar.repository.TripStatusLogRepository;
import umastar.service.TripStopStatusService;
import umastar.statemachine.TripStateMachine;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class TripStopStatusServiceImpl implements TripStopStatusService {

    /** Các chuyển trạng thái điểm dừng mà Coordinator được phép; mọi chuyển khác bị từ chối. */
    private static final Map<StopStatus, Set<StopStatus>> ALLOWED = new EnumMap<>(StopStatus.class);

    static {
        ALLOWED.put(StopStatus.PENDING, EnumSet.of(StopStatus.ARRIVED, StopStatus.SKIPPED));
        ALLOWED.put(StopStatus.ARRIVED, EnumSet.of(StopStatus.CLEARED, StopStatus.PENDING));
        ALLOWED.put(StopStatus.CLEARED, EnumSet.of(StopStatus.ARRIVED));
        ALLOWED.put(StopStatus.SKIPPED, EnumSet.of(StopStatus.PENDING, StopStatus.ARRIVED));
    }

    private final TripRepository tripRepository;
    private final TripStatusLogRepository statusLogRepository;
    private final TripStatusLogMapper statusLogMapper;
    private final Clock clock;

    @Autowired
    public TripStopStatusServiceImpl(TripRepository tripRepository,
                                     TripStatusLogRepository statusLogRepository,
                                     TripStatusLogMapper statusLogMapper) {
        this(tripRepository, statusLogRepository, statusLogMapper, Clock.systemUTC());
    }

    TripStopStatusServiceImpl(TripRepository tripRepository,
                              TripStatusLogRepository statusLogRepository,
                              TripStatusLogMapper statusLogMapper,
                              Clock clock) {
        this.tripRepository = tripRepository;
        this.statusLogRepository = statusLogRepository;
        this.statusLogMapper = statusLogMapper;
        this.clock = clock;
    }

    /** Thứ tự kiểm tra: chuyến → đúng Coordinator → chuyến đang chạy → điểm dừng → chuyển trạng thái → loại điểm → giờ → thứ tự lộ trình; chỉ ghi khi mọi kiểm tra qua. */
    @Override
    @Transactional
    public TripStatusLogResponse adjustStopStatus(UUID coordinatorId, UUID tripId, UUID stopId, AdjustStopStatusRequest request) {
        Trip trip = tripRepository.findWithDetailsById(tripId).orElseThrow(() -> new AppException(ErrorCode.TRIP_NOT_FOUND));
        TripServiceImpl.requireAssignedCoordinator(trip.getOrder(), coordinatorId);
        if (trip.getStatus() != TripStatus.DEPARTED && trip.getStatus() != TripStatus.IN_TRANSIT) {
            throw new AppException(ErrorCode.TRIP_NOT_IN_PROGRESS);
        }
        TripStop stop = trip.getStops().stream()
                .filter(s -> stopId.equals(s.getId()))
                .findFirst()
                .orElseThrow(() -> new AppException(ErrorCode.TRIP_STOP_NOT_FOUND));
        if (stop.getStopType() == StopType.ORIGIN) {
            throw new AppException(ErrorCode.TRIP_STOP_INVALID, "Điểm xuất phát được ghi nhận khi bắt đầu chuyến, không điều chỉnh thủ công");
        }

        StopStatus current = stop.getStatus();
        StopStatus target = request.status();
        requireAllowedTransition(stop, current, target);
        if (target == StopStatus.CLEARED && stop.getStopType() != StopType.CUSTOMS) {
            throw new AppException(ErrorCode.TRIP_STOP_INVALID, "Chỉ điểm dừng hải quan (CUSTOMS) mới có trạng thái đã thông quan");
        }
        Instant now = clock.instant();
        Instant occurredAt = request.occurredAt() == null ? now : request.occurredAt();
        validateOccurredAt(trip, stop, target, occurredAt, now);
        requireRouteOrder(trip, stop, target);

        apply(stop, target, occurredAt);
        // Có điểm dừng được xác nhận đến/thông quan nghĩa là chuyến đã đang trên đường.
        if (trip.getStatus() == TripStatus.DEPARTED && (target == StopStatus.ARRIVED || target == StopStatus.CLEARED)) {
            TripStateMachine.requireTransition(trip.getStatus(), TripStatus.IN_TRANSIT);
            trip.setStatus(TripStatus.IN_TRANSIT);
        }
        Trip saved = tripRepository.saveAndFlush(trip);

        TripStatusLog log = statusLogRepository.save(statusLogMapper.toManualLog(
                saved, stop, saved.getOrder().getCoordinator(), logStatusFor(target), occurredAt, request.reason()));
        return statusLogMapper.toResponse(log);
    }

    // ===================== kiểm tra =====================

    private static void requireAllowedTransition(TripStop stop, StopStatus current, StopStatus target) {
        if (current == target) {
            throw new AppException(ErrorCode.TRIP_STATUS_LOG_DUPLICATE,
                    "Điểm dừng " + stop.getLocationName() + " đã ở trạng thái " + target);
        }
        if (!ALLOWED.getOrDefault(current, Set.of()).contains(target)) {
            throw new AppException(ErrorCode.TRIP_STOP_INVALID_TRANSITION,
                    "Không thể chuyển điểm dừng " + stop.getLocationName() + " từ " + current + " sang " + target);
        }
    }

    /**
     * Giờ sự việc: không ở tương lai quá 5 phút, không trước giờ xuất phát thực tế. Với giờ đến: không trước giờ đến của các điểm trước;
     * với giờ thông quan: không trước giờ đến của chính điểm đó. Khác với báo cáo của tài xế, không giới hạn 24 giờ vì Coordinator có thể bổ sung muộn.
     */
    private static void validateOccurredAt(Trip trip, TripStop stop, StopStatus target, Instant occurredAt, Instant now) {
        if (occurredAt.isAfter(now.plus(TripExecutionServiceImpl.MAX_FUTURE_SKEW))) {
            throw new AppException(ErrorCode.TRIP_STATUS_LOG_INVALID, "Giờ xảy ra không được ở tương lai");
        }
        if (trip.getActualStart() != null && occurredAt.isBefore(trip.getActualStart())) {
            throw new AppException(ErrorCode.TRIP_STATUS_LOG_INVALID, "Giờ xảy ra không được trước giờ xuất phát thực tế của chuyến");
        }
        if (target == StopStatus.CLEARED && stop.getActualArrival() != null && occurredAt.isBefore(stop.getActualArrival())) {
            throw new AppException(ErrorCode.TRIP_STATUS_LOG_INVALID, "Giờ thông quan không được trước giờ đến điểm dừng");
        }
        if (target == StopStatus.ARRIVED) {
            Instant previousArrival = trip.getStops().stream()
                    .filter(s -> s.getSequenceNo() < stop.getSequenceNo())
                    .map(TripStop::getActualArrival)
                    .filter(Objects::nonNull)
                    .max(Comparator.naturalOrder())
                    .orElse(null);
            if (previousArrival != null && occurredAt.isBefore(previousArrival)) {
                throw new AppException(ErrorCode.TRIP_STATUS_LOG_INVALID, "Giờ đến điểm dừng không được trước giờ đến điểm dừng trước đó");
            }
        }
    }

    /** Giữ lộ trình nhất quán: đã đến một điểm thì mọi điểm trước phải được xử lý; hoàn tác một điểm thì các điểm sau phải chưa được xử lý. */
    private static void requireRouteOrder(Trip trip, TripStop stop, StopStatus target) {
        if (target == StopStatus.ARRIVED) {
            trip.getStops().stream()
                    .filter(s -> s.getSequenceNo() < stop.getSequenceNo() && s.getStatus() == StopStatus.PENDING)
                    .min(Comparator.comparingInt(TripStop::getSequenceNo))
                    .ifPresent(pending -> {
                        throw new AppException(ErrorCode.TRIP_STOP_OUT_OF_ORDER, "Cần xử lý điểm dừng " + pending.getLocationName()
                                + " (thứ tự " + pending.getSequenceNo() + ") trước, có thể đánh dấu bỏ qua");
                    });
        } else if (target == StopStatus.PENDING) {
            trip.getStops().stream()
                    .filter(s -> s.getSequenceNo() > stop.getSequenceNo() && s.getStatus() != StopStatus.PENDING)
                    .min(Comparator.comparingInt(TripStop::getSequenceNo))
                    .ifPresent(later -> {
                        throw new AppException(ErrorCode.TRIP_STOP_OUT_OF_ORDER, "Cần đưa điểm dừng " + later.getLocationName()
                                + " (thứ tự " + later.getSequenceNo() + ") về PENDING trước");
                    });
        }
    }

    // ===================== áp dụng =====================

    private static void apply(TripStop stop, StopStatus target, Instant occurredAt) {
        switch (target) {
            case ARRIVED -> {
                // Từ CLEARED về ARRIVED thì giữ giờ đến cũ; từ PENDING/SKIPPED mới ghi giờ đến.
                if (stop.getActualArrival() == null) {
                    stop.setActualArrival(occurredAt);
                }
            }
            case PENDING -> {
                stop.setActualArrival(null);
                stop.setActualDeparture(null);
            }
            case CLEARED, SKIPPED -> {
                // chỉ đổi trạng thái
            }
        }
        stop.setStatus(target);
    }

    private static TripLogStatus logStatusFor(StopStatus target) {
        return switch (target) {
            case ARRIVED -> TripLogStatus.ARRIVED_STOP;
            case CLEARED -> TripLogStatus.CUSTOMS_CLEARED;
            case SKIPPED -> TripLogStatus.STOP_SKIPPED;
            case PENDING -> TripLogStatus.STOP_REVERTED;
        };
    }
}
