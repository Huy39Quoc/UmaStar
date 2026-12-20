package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.config.JobProperties;
import umastar.config.TrackingProperties;
import umastar.entity.Customer;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripStop;
import umastar.entity.User;
import umastar.entity.Vehicle;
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
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TripMonitorServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");

    @Mock
    private TripRepository tripRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;

    private TripMonitorServiceImpl service() {
        JobProperties jobProps = new JobProperties();
        jobProps.setGpsLostMinutes(15);
        jobProps.setDelayStopGraceMinutes(30);
        jobProps.setDelayAlertCooldownMinutes(120);
        TrackingProperties trackingProps = new TrackingProperties();
        trackingProps.setAlertCooldownMinutes(30);
        return new TripMonitorServiceImpl(tripRepository, userRepository, notificationService,
                jobProps, trackingProps, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void monitorsGpsLostAndDelaysExcludingAirStallFromGpsCheckAndNotifyingCustomerOnLateArrival() {
        UUID coordId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();
        UUID custUserId = UUID.randomUUID();

        // Trip 1: HORSE_TRUCK lost GPS (20m ago) + past plannedEnd -> both GPS & DELAY (with Customer)
        Trip truckTrip = trip(1, coordId, custUserId, VehicleType.HORSE_TRUCK,
                NOW.minusSeconds(20 * 60L), NOW.minusSeconds(10 * 60L), null);

        // Trip 2: AIR_STALL (no GPS alert even without location) + intermediate stop overdue -> only stop DELAY (no Customer)
        TripStop nextStop = new TripStop();
        nextStop.setSequenceNo(2);
        nextStop.setLocationName("Sân bay Narita");
        nextStop.setStatus(StopStatus.PENDING);
        nextStop.setPlannedArrival(NOW.minusSeconds(45 * 60L));
        Trip airTrip = trip(2, coordId, custUserId, VehicleType.AIR_STALL,
                NOW.minusSeconds(60 * 60L), NOW.plusSeconds(3600), nextStop);

        when(tripRepository.findByStatuses(List.of(TripStatus.DEPARTED, TripStatus.IN_TRANSIT)))
                .thenReturn(List.of(truckTrip, airTrip));
        when(userRepository.findIdsByRoleAndStatus(Role.LOGISTICS_MANAGER, UserStatus.ACTIVE))
                .thenReturn(List.of(managerId));
        when(notificationService.existsSince(any(), eq(NotificationType.INCIDENT_ALERT), any(), any()))
                .thenReturn(false);

        TripMonitorService.TripMonitorResult res = service().checkRunningTrips();
        assertEquals(1, res.gpsLostAlerts());
        assertEquals(2, res.delayAlerts());

        // Late arrival on truckTrip notifies Customer as well
        verify(notificationService).notifyUsers(
                argThat(list -> list.containsAll(List.of(coordId, managerId, custUserId))),
                eq(NotificationType.INCIDENT_ALERT),
                argThat(title -> title.startsWith(TripMonitorServiceImpl.DELAY_TAG + " Chuyến 1 trễ giờ đến")),
                any(),
                eq(truckTrip.getOrder().getId()),
                eq(truckTrip.getId()));

        // Intermediate stop delay on airTrip notifies Coordinator + Manager only (NOT Customer)
        verify(notificationService).notifyUsers(
                eq(List.of(coordId, managerId)),
                eq(NotificationType.INCIDENT_ALERT),
                argThat(title -> title.startsWith(TripMonitorServiceImpl.DELAY_TAG + " Chuyến 2 trễ mốc")),
                any(),
                eq(airTrip.getOrder().getId()),
                eq(airTrip.getId()));
    }

    private static Trip trip(int seq, UUID coordId, UUID custUserId, VehicleType vehicleType,
                             Instant lastGpsOrStart, Instant plannedEnd, TripStop pendingStop) {
        User coord = new User();
        coord.setId(coordId);
        User custUser = new User();
        custUser.setId(custUserId);
        Customer customer = new Customer();
        customer.setUser(custUser);

        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode("ORD-MON-" + seq);
        order.setCoordinator(coord);
        order.setCustomer(customer);

        Vehicle vehicle = new Vehicle();
        vehicle.setVehicleType(vehicleType);

        Trip t = new Trip();
        t.setId(UUID.randomUUID());
        t.setOrder(order);
        t.setVehicle(vehicle);
        t.setSequenceNo(seq);
        t.setStatus(TripStatus.IN_TRANSIT);
        t.setActualStart(lastGpsOrStart);
        t.setLastLocationAt(lastGpsOrStart);
        t.setPlannedEnd(plannedEnd);
        if (pendingStop != null) {
            t.getStops().add(pendingStop);
        }
        return t;
    }
}

