package umastar.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.config.TrackingProperties;
import umastar.dto.request.UpdateTripLocationRequest;
import umastar.dto.response.TripLocationResponse;
import umastar.entity.Incident;
import umastar.entity.Trip;
import umastar.entity.TripLocationLog;
import umastar.entity.TripStop;
import umastar.entity.User;
import umastar.enums.IncidentStatus;
import umastar.enums.IncidentType;
import umastar.enums.NotificationType;
import umastar.enums.Role;
import umastar.enums.Severity;
import umastar.enums.TripStatus;
import umastar.enums.UserStatus;
import umastar.enums.VehicleType;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.repository.IncidentRepository;
import umastar.repository.TripLocationLogRepository;
import umastar.repository.TripRepository;
import umastar.repository.UserRepository;
import umastar.service.NotificationService;
import umastar.service.TripLocationService;
import umastar.util.GeoUtils;
import umastar.util.GeoUtils.Point;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class TripLocationServiceImpl implements TripLocationService {

    /** Sự cố còn đang xử lý: chưa phát lại cảnh báo cùng loại. */
    private static final Set<IncidentStatus> ACTIVE_INCIDENT_STATUSES = EnumSet.of(IncidentStatus.OPEN, IncidentStatus.HANDLING);

    private final TripRepository tripRepository;
    private final TripLocationLogRepository locationLogRepository;
    private final IncidentRepository incidentRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final TrackingProperties properties;
    private final Clock clock;

    @Autowired
    public TripLocationServiceImpl(TripRepository tripRepository,
                                   TripLocationLogRepository locationLogRepository,
                                   IncidentRepository incidentRepository,
                                   UserRepository userRepository,
                                   NotificationService notificationService,
                                   TrackingProperties properties) {
        this(tripRepository, locationLogRepository, incidentRepository, userRepository, notificationService, properties, Clock.systemUTC());
    }

    TripLocationServiceImpl(TripRepository tripRepository,
                            TripLocationLogRepository locationLogRepository,
                            IncidentRepository incidentRepository,
                            UserRepository userRepository,
                            NotificationService notificationService,
                            TrackingProperties properties,
                            Clock clock) {
        this.tripRepository = tripRepository;
        this.locationLogRepository = locationLogRepository;
        this.incidentRepository = incidentRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.properties = properties;
        this.clock = clock;
    }

    /** Thứ tự: chuyến → người gửi được phân công → chuyến đang chạy → giới hạn tần suất → ghi vị trí/lịch sử → cảnh báo tự động. */
    @Override
    @Transactional
    public TripLocationResponse updateLocation(UUID userId, UUID tripId, UpdateTripLocationRequest request) {
        Trip trip = tripRepository.findWithDetailsById(tripId).orElseThrow(() -> new AppException(ErrorCode.TRIP_NOT_FOUND));
        User sender = TripExecutionServiceImpl.requireAssignedStaff(trip, userId);
        if (trip.getStatus() != TripStatus.DEPARTED && trip.getStatus() != TripStatus.IN_TRANSIT) {
            throw new AppException(ErrorCode.TRIP_NOT_IN_PROGRESS);
        }
        Instant now = clock.instant();
        requireNotTooFrequent(trip, now);

        double lat = request.latitude();
        double lng = request.longitude();
        // Các điểm đã lưu trong khoảng đứng yên phải đọc trước khi lưu điểm mới (xem detectUnexpectedStop).
        List<IncidentType> alerts = new ArrayList<>();
        boolean recorded = shouldRecord(tripId, lat, lng, now);

        List<TripLocationLog> recentLogs = List.of();
        // Không có điểm dừng nào có tọa độ thì không xác định được "ngoài điểm dừng", nên không xét dừng bất thường (tránh báo oan khi chờ tại điểm đi).
        if (trip.getVehicle().getVehicleType() != VehicleType.AIR_STALL && hasStopCoordinates(trip)
                && !isInsideAnyStopGeofence(trip, lat, lng)
                && !hasActiveOrRecentAlert(tripId, IncidentType.UNEXPECTED_STOP, now)) {
            recentLogs = locationLogRepository.findByTripIdAndRecordedAtGreaterThanEqualOrderByRecordedAtAsc(
                    tripId, now.minus(Duration.ofMinutes(properties.getUnexpectedStopMinutes())));
        }

        tripRepository.updateLocation(tripId, lat, lng, now);
        if (recorded) {
            locationLogRepository.save(newLog(trip, sender, request, now));
        }

        if (trip.getVehicle().getVehicleType() != VehicleType.AIR_STALL) {
            raiseRouteDeviationIfNeeded(trip, sender, lat, lng, now, alerts);
            raiseUnexpectedStopIfNeeded(trip, sender, lat, lng, now, recentLogs, alerts);
        }
        return new TripLocationResponse(tripId, lat, lng, request.speedKmh(), request.heading(), now, recorded, List.copyOf(alerts));
    }

    // ===================== giới hạn tần suất & lịch sử =====================

    private void requireNotTooFrequent(Trip trip, Instant now) {
        Instant last = trip.getLastLocationAt();
        if (last != null && now.isBefore(last.plusSeconds(properties.getMinUpdateIntervalSeconds()))) {
            throw new AppException(ErrorCode.TOO_MANY_REQUESTS,
                    "Chỉ được cập nhật vị trí tối đa 1 lần mỗi " + properties.getMinUpdateIntervalSeconds() + " giây");
        }
    }

    /** Lưu khi chưa có điểm nào, đã di chuyển đủ xa, hoặc đã đủ lâu kể từ điểm lưu trước (để xe đứng yên vẫn có dấu vết theo thời gian). */
    private boolean shouldRecord(UUID tripId, double lat, double lng, Instant now) {
        Optional<TripLocationLog> last = locationLogRepository.findFirstByTripIdOrderByRecordedAtDesc(tripId);
        if (last.isEmpty()) {
            return true;
        }
        double moved = GeoUtils.distanceMeters(last.get().getLatitude(), last.get().getLongitude(), lat, lng);
        boolean farEnough = moved >= properties.getHistoryMinDistanceMeters();
        boolean longEnough = !now.isBefore(last.get().getRecordedAt().plusSeconds(properties.getHistoryMinIntervalSeconds()));
        return farEnough || longEnough;
    }

    private static TripLocationLog newLog(Trip trip, User sender, UpdateTripLocationRequest request, Instant now) {
        TripLocationLog log = new TripLocationLog();
        log.setTrip(trip);
        log.setLatitude(request.latitude());
        log.setLongitude(request.longitude());
        log.setSpeedKmh(request.speedKmh());
        log.setHeading(request.heading());
        log.setRecordedAt(now);
        log.setReportedBy(sender);
        return log;
    }

    // ===================== cảnh báo tự động =====================

    /** Lệch tuyến: cách đường gấp khúc nối các điểm dừng có tọa độ quá ngưỡng; cần ít nhất hai điểm dừng có tọa độ để có tuyến. */
    private void raiseRouteDeviationIfNeeded(Trip trip, User sender, double lat, double lng, Instant now, List<IncidentType> alerts) {
        List<Point> route = routePoints(trip);
        double distanceMeters = GeoUtils.distanceToPolylineMeters(new Point(lat, lng), route);
        if (Double.isNaN(distanceMeters) || distanceMeters <= properties.getRouteDeviationKm() * 1000) {
            return;
        }
        String description = String.format(Locale.ROOT, "Hệ thống tự phát hiện: xe cách tuyến dự kiến khoảng %.1f km (ngưỡng %.1f km).",
                distanceMeters / 1000, properties.getRouteDeviationKm());
        if (raiseAlert(trip, sender, IncidentType.ROUTE_DEVIATION, description, lat, lng, now)) {
            alerts.add(IncidentType.ROUTE_DEVIATION);
        }
    }

    /**
     * Dừng bất thường: xe không ở gần điểm dừng nào, mà mọi điểm đã lưu trong {@code unexpectedStopMinutes} phút qua đều nằm trong bán
     * kính đứng yên quanh vị trí hiện tại. Cần có điểm lưu ở đầu khoảng thời gian đó (cách đầu khoảng không quá 2 chu kỳ lưu) để chắc
     * chắn thiết bị đã báo liên tục chứ không phải mới bắt đầu gửi. Chuyến không có điểm dừng nào có tọa độ thì không xét.
     */
    private void raiseUnexpectedStopIfNeeded(Trip trip, User sender, double lat, double lng, Instant now,
                                             List<TripLocationLog> recentLogs, List<IncidentType> alerts) {
        if (recentLogs.isEmpty()) {
            return;
        }
        Instant windowStart = now.minus(Duration.ofMinutes(properties.getUnexpectedStopMinutes()));
        Instant coverageDeadline = windowStart.plusSeconds(2 * properties.getHistoryMinIntervalSeconds());
        if (recentLogs.get(0).getRecordedAt().isAfter(coverageDeadline)) {
            return;
        }
        boolean stationary = recentLogs.stream().allMatch(l ->
                GeoUtils.distanceMeters(l.getLatitude(), l.getLongitude(), lat, lng) <= properties.getStationaryRadiusMeters());
        if (!stationary) {
            return;
        }
        String description = "Hệ thống tự phát hiện: xe đứng yên khoảng " + properties.getUnexpectedStopMinutes()
                + " phút ngoài các điểm dừng của lịch trình.";
        if (raiseAlert(trip, sender, IncidentType.UNEXPECTED_STOP, description, lat, lng, now)) {
            alerts.add(IncidentType.UNEXPECTED_STOP);
        }
    }

    /** Tạo sự cố tự động và thông báo; trả false (không làm gì) nếu cảnh báo cùng loại còn mở hoặc vừa phát trong thời gian chờ. */
    private boolean raiseAlert(Trip trip, User sender, IncidentType type, String description, double lat, double lng, Instant now) {
        if (hasActiveOrRecentAlert(trip.getId(), type, now)) {
            return false;
        }
        Incident incident = new Incident();
        incident.setTrip(trip);
        incident.setIncidentType(type);
        incident.setSeverity(Severity.MEDIUM);
        incident.setDescription(description);
        incident.setLatitude(lat);
        incident.setLongitude(lng);
        // Sự cố tự động ghi nhận dưới tên người đang mang thiết bị gửi vị trí.
        incident.setReportedBy(sender);
        incident.setReportedAt(now);
        incident.setStatus(IncidentStatus.OPEN);
        incidentRepository.save(incident);

        List<UUID> recipients = new ArrayList<>();
        if (trip.getOrder().getCoordinator() != null) {
            recipients.add(trip.getOrder().getCoordinator().getId());
        }
        recipients.addAll(userRepository.findIdsByRoleAndStatus(Role.LOGISTICS_MANAGER, UserStatus.ACTIVE));
        String label = type == IncidentType.ROUTE_DEVIATION ? "lệch tuyến" : "dừng bất thường";
        notificationService.notifyUsers(recipients, NotificationType.INCIDENT_ALERT,
                "Cảnh báo " + label + ": chuyến " + trip.getSequenceNo() + " của đơn " + trip.getOrder().getOrderCode(),
                description, trip.getOrder().getId(), trip.getId());
        return true;
    }

    private boolean hasActiveOrRecentAlert(UUID tripId, IncidentType type, Instant now) {
        return incidentRepository.existsActiveOrRecent(tripId, type, ACTIVE_INCIDENT_STATUSES,
                now.minus(Duration.ofMinutes(properties.getAlertCooldownMinutes())));
    }

    // ===================== hình học theo lịch trình =====================

    /** Các điểm dừng có đủ tọa độ, theo thứ tự lịch trình. */
    private static List<Point> routePoints(Trip trip) {
        return trip.getStops().stream()
                .filter(s -> s.getLatitude() != null && s.getLongitude() != null)
                .sorted(Comparator.comparingInt(TripStop::getSequenceNo))
                .map(s -> new Point(s.getLatitude(), s.getLongitude()))
                .toList();
    }

    private static boolean hasStopCoordinates(Trip trip) {
        return trip.getStops().stream().anyMatch(s -> s.getLatitude() != null && s.getLongitude() != null);
    }

    private boolean isInsideAnyStopGeofence(Trip trip, double lat, double lng) {
        return trip.getStops().stream()
                .filter(s -> s.getLatitude() != null && s.getLongitude() != null)
                .map((TripStop s) -> GeoUtils.distanceMeters(lat, lng, s.getLatitude(), s.getLongitude()))
                .anyMatch(d -> d <= properties.getStopGeofenceMeters());
    }
}
