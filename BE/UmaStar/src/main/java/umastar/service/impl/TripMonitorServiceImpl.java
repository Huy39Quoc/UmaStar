package umastar.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.config.JobProperties;
import umastar.config.TrackingProperties;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripStop;
import umastar.enums.NotificationType;
import umastar.enums.Role;
import umastar.enums.StopStatus;
import umastar.enums.TripStatus;
import umastar.enums.UserStatus;
import umastar.enums.VehicleType;
import umastar.repository.TripRepository;
import umastar.repository.UserRepository;
import umastar.service.NotificationService;
import umastar.service.TripMonitorService;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class TripMonitorServiceImpl implements TripMonitorService {

    static final String GPS_LOST_TAG = "[GPS_SIGNAL_LOST]";
    static final String DELAY_TAG = "[DELAY_WARNING]";

    private static final List<TripStatus> RUNNING = List.of(TripStatus.DEPARTED, TripStatus.IN_TRANSIT);

    private final TripRepository tripRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final JobProperties jobProperties;
    private final TrackingProperties trackingProperties;
    private final Clock clock;

    @Autowired
    public TripMonitorServiceImpl(TripRepository tripRepository,
                                  UserRepository userRepository,
                                  NotificationService notificationService,
                                  JobProperties jobProperties,
                                  TrackingProperties trackingProperties) {
        this(tripRepository, userRepository, notificationService, jobProperties, trackingProperties, Clock.systemUTC());
    }

    TripMonitorServiceImpl(TripRepository tripRepository,
                           UserRepository userRepository,
                           NotificationService notificationService,
                           JobProperties jobProperties,
                           TrackingProperties trackingProperties,
                           Clock clock) {
        this.tripRepository = tripRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.jobProperties = jobProperties;
        this.trackingProperties = trackingProperties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public TripMonitorResult checkRunningTrips() {
        Instant now = clock.instant();
        List<Trip> trips = tripRepository.findByStatuses(RUNNING);
        if (trips.isEmpty()) {
            return new TripMonitorResult(0, 0);
        }
        List<UUID> managers = userRepository.findIdsByRoleAndStatus(Role.LOGISTICS_MANAGER, UserStatus.ACTIVE);
        int gps = 0;
        int delay = 0;
        for (Trip trip : trips) {
            if (checkGps(trip, managers, now)) {
                gps++;
            }
            if (checkDelay(trip, managers, now)) {
                delay++;
            }
        }
        return new TripMonitorResult(gps, delay);
    }

    // ===================== mất tín hiệu GPS =====================

    /** Xe AIR_STALL không có thiết bị GPS riêng nên không xét. Mốc so sánh là vị trí cuối, chưa có thì là giờ xuất phát thực tế. */
    private boolean checkGps(Trip trip, List<UUID> managers, Instant now) {
        if (trip.getVehicle() != null && trip.getVehicle().getVehicleType() == VehicleType.AIR_STALL) {
            return false;
        }
        Instant reference = trip.getLastLocationAt() != null ? trip.getLastLocationAt() : trip.getActualStart();
        if (reference == null || reference.isAfter(now.minus(Duration.ofMinutes(jobProperties.getGpsLostMinutes())))) {
            return false;
        }
        TransportOrder order = trip.getOrder();
        String prefix = GPS_LOST_TAG + " Chuyến " + trip.getSequenceNo() + " ";
        Instant since = now.minus(Duration.ofMinutes(trackingProperties.getAlertCooldownMinutes()));
        if (notificationService.existsSince(order.getId(), NotificationType.INCIDENT_ALERT, prefix, since)) {
            return false;
        }
        long minutes = Duration.between(reference, now).toMinutes();
        String last = trip.getLastLocationAt() != null ? "lần cuối lúc " + trip.getLastLocationAt() : "chưa nhận được vị trí nào từ khi xuất phát";
        notificationService.notifyUsers(coordinatorAnd(order, managers), NotificationType.INCIDENT_ALERT,
                prefix + "của đơn " + order.getOrderCode() + " mất tín hiệu GPS",
                "Chưa nhận được vị trí GPS trong " + minutes + " phút (" + last + "). Vui lòng liên hệ tài xế.",
                order.getId(), trip.getId());
        return true;
    }

    // ===================== trễ giờ =====================

    /** Ưu tiên cảnh báo quá giờ kết thúc dự kiến; nếu chưa quá thì xét điểm dừng tiếp theo chưa đến. */
    private boolean checkDelay(Trip trip, List<UUID> managers, Instant now) {
        TransportOrder order = trip.getOrder();
        Instant since = now.minus(Duration.ofMinutes(jobProperties.getDelayAlertCooldownMinutes()));

        if (trip.getPlannedEnd() != null && now.isAfter(trip.getPlannedEnd())) {
            String prefix = DELAY_TAG + " Chuyến " + trip.getSequenceNo() + " trễ giờ đến";
            if (notificationService.existsSince(order.getId(), NotificationType.INCIDENT_ALERT, prefix, since)) {
                return false;
            }
            long late = Duration.between(trip.getPlannedEnd(), now).toMinutes();
            List<UUID> recipients = coordinatorAnd(order, managers);
            if (order.getCustomer() != null && order.getCustomer().getUser() != null) {
                recipients.add(order.getCustomer().getUser().getId());
            }
            notificationService.notifyUsers(recipients, NotificationType.INCIDENT_ALERT,
                    prefix + " của đơn " + order.getOrderCode(),
                    "Chuyến đã quá giờ kết thúc dự kiến " + trip.getPlannedEnd() + " được " + late + " phút nhưng chưa bàn giao.",
                    order.getId(), trip.getId());
            return true;
        }

        Optional<TripStop> next = nextPendingStop(trip);
        if (next.isEmpty() || next.get().getPlannedArrival() == null) {
            return false;
        }
        Instant dueWithGrace = next.get().getPlannedArrival().plus(Duration.ofMinutes(jobProperties.getDelayStopGraceMinutes()));
        if (!now.isAfter(dueWithGrace)) {
            return false;
        }
        String prefix = DELAY_TAG + " Chuyến " + trip.getSequenceNo() + " trễ mốc";
        if (notificationService.existsSince(order.getId(), NotificationType.INCIDENT_ALERT, prefix, since)) {
            return false;
        }
        long late = Duration.between(next.get().getPlannedArrival(), now).toMinutes();
        notificationService.notifyUsers(coordinatorAnd(order, managers), NotificationType.INCIDENT_ALERT,
                prefix + " của đơn " + order.getOrderCode(),
                "Chưa đến điểm dừng " + next.get().getLocationName() + " (dự kiến " + next.get().getPlannedArrival() + ", trễ " + late + " phút).",
                order.getId(), trip.getId());
        return true;
    }

    /** Điểm dừng đầu tiên theo thứ tự mà chuyến chưa đến. */
    private static Optional<TripStop> nextPendingStop(Trip trip) {
        return trip.getStops().stream()
                .filter(s -> s.getStatus() == StopStatus.PENDING)
                .min(Comparator.comparingInt(TripStop::getSequenceNo));
    }

    /** Danh sách người nhận gồm Coordinator phụ trách (nếu có) và các Manager; luôn là danh sách mới để nơi gọi thêm người nhận. */
    private static List<UUID> coordinatorAnd(TransportOrder order, List<UUID> managers) {
        List<UUID> recipients = new ArrayList<>();
        if (order.getCoordinator() != null) {
            recipients.add(order.getCoordinator().getId());
        }
        recipients.addAll(managers);
        return recipients;
    }
}
