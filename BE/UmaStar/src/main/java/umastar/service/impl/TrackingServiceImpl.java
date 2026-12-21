package umastar.service.impl;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.response.HorseConditionResponse;
import umastar.dto.response.OrderTrackingResponse;
import umastar.dto.response.TrackingIncidentResponse;
import umastar.dto.response.TrackingPointResponse;
import umastar.dto.response.TripStatusLogResponse;
import umastar.dto.response.TripStopResponse;
import umastar.dto.response.TripTrackingResponse;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripLocationLog;
import umastar.enums.IncidentStatus;
import umastar.enums.Role;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.HorseConditionMapper;
import umastar.mapper.TrackingMapper;
import umastar.mapper.TripStatusLogMapper;
import umastar.mapper.TripStopMapper;
import umastar.repository.HorseConditionLogRepository;
import umastar.repository.IncidentRepository;
import umastar.repository.TransportOrderRepository;
import umastar.repository.TripLocationLogRepository;
import umastar.repository.TripRepository;
import umastar.repository.TripStatusLogRepository;
import umastar.service.TrackingService;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class TrackingServiceImpl implements TrackingService {

    /** Số điểm hành trình tối đa trả về trong một lần (lấy các điểm mới nhất). */
    static final int MAX_PATH_POINTS = 2000;
    private static final Set<IncidentStatus> OPEN_INCIDENT_STATUSES = Set.of(IncidentStatus.OPEN, IncidentStatus.HANDLING);

    private final TripRepository tripRepository;
    private final TransportOrderRepository orderRepository;
    private final TripStatusLogRepository statusLogRepository;
    private final TripLocationLogRepository locationLogRepository;
    private final IncidentRepository incidentRepository;
    private final HorseConditionLogRepository horseConditionRepository;
    private final TripStopMapper stopMapper;
    private final TripStatusLogMapper statusLogMapper;
    private final HorseConditionMapper horseConditionMapper;
    private final TrackingMapper trackingMapper;

    public TrackingServiceImpl(TripRepository tripRepository,
                               TransportOrderRepository orderRepository,
                               TripStatusLogRepository statusLogRepository,
                               TripLocationLogRepository locationLogRepository,
                               IncidentRepository incidentRepository,
                               HorseConditionLogRepository horseConditionRepository,
                               TripStopMapper stopMapper,
                               TripStatusLogMapper statusLogMapper,
                               HorseConditionMapper horseConditionMapper,
                               TrackingMapper trackingMapper) {
        this.tripRepository = tripRepository;
        this.orderRepository = orderRepository;
        this.statusLogRepository = statusLogRepository;
        this.locationLogRepository = locationLogRepository;
        this.incidentRepository = incidentRepository;
        this.horseConditionRepository = horseConditionRepository;
        this.stopMapper = stopMapper;
        this.statusLogMapper = statusLogMapper;
        this.horseConditionMapper = horseConditionMapper;
        this.trackingMapper = trackingMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public TripTrackingResponse getTripTracking(UUID userId, Role role, UUID tripId, Instant since) {
        Trip trip = tripRepository.findWithDetailsById(tripId).orElseThrow(() -> new AppException(ErrorCode.TRIP_NOT_FOUND));
        TripAccess.requireCanView(trip, userId, role);
        return buildTracking(trip, since);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderTrackingResponse getOrderTracking(UUID userId, Role role, UUID orderId) {
        TransportOrder order = orderRepository.findById(orderId).orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));
        TripAccess.requireCanViewOrder(order, userId, role);

        List<Trip> trips = tripRepository.findByOrderIdOrderBySequenceNoAsc(orderId);
        if (role == Role.DRIVER || role == Role.ESCORT) {
            trips = trips.stream().filter(t -> TripAccess.isAssigned(t, userId)).toList();
            if (trips.isEmpty()) {
                throw new AppException(ErrorCode.TRIP_NOT_ASSIGNED_STAFF);
            }
        }
        List<TripTrackingResponse> tripResponses = new ArrayList<>();
        for (Trip trip : trips) {
            tripResponses.add(buildTracking(trip, null));
        }
        return new OrderTrackingResponse(order.getId(), order.getOrderCode(), order.getStatus(), tripResponses);
    }

    // ===================== dựng dữ liệu =====================

    private TripTrackingResponse buildTracking(Trip trip, Instant since) {
        UUID tripId = trip.getId();
        List<TripStopResponse> stops = trip.getStops().stream().map(stopMapper::toStopResponse).toList();
        List<TripStatusLogResponse> statusLogs = statusLogRepository.findByTripIdOrderByReportedAtAsc(tripId).stream()
                .map(statusLogMapper::toResponse).toList();
        List<TrackingIncidentResponse> incidents = incidentRepository
                .findByTripIdAndStatusInOrderByReportedAtDesc(tripId, OPEN_INCIDENT_STATUSES).stream()
                .map(trackingMapper::toIncident).toList();
        List<HorseConditionResponse> horseHealth = horseConditionRepository.findLatestPerHorse(tripId).stream()
                .map(horseConditionMapper::toResponse).toList();

        List<TripLocationLog> points;
        boolean truncated = false;
        if (since != null) {
            points = locationLogRepository.findByTripIdAndRecordedAtGreaterThanEqualOrderByRecordedAtAsc(tripId, since);
        } else {
            // Lấy MAX + 1 điểm mới nhất để biết còn điểm cũ hơn hay không, rồi đảo về thứ tự thời gian tăng dần.
            points = new ArrayList<>(locationLogRepository.findByTripIdOrderByRecordedAtDesc(tripId, PageRequest.of(0, MAX_PATH_POINTS + 1)));
            if (points.size() > MAX_PATH_POINTS) {
                truncated = true;
                points = new ArrayList<>(points.subList(0, MAX_PATH_POINTS));
            }
            Collections.reverse(points);
        }
        List<TrackingPointResponse> path = points.stream().map(trackingMapper::toPoint).toList();
        return trackingMapper.toTracking(trip, stops, statusLogs, path, truncated, incidents, horseHealth);
    }
}
