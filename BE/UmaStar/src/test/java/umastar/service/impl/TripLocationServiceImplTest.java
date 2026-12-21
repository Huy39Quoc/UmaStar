package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.config.TrackingProperties;
import umastar.dto.request.UpdateTripLocationRequest;
import umastar.dto.response.TripLocationResponse;
import umastar.entity.Incident;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.TripLocationLog;
import umastar.entity.TripStop;
import umastar.entity.User;
import umastar.entity.Vehicle;
import umastar.enums.AssignmentRole;
import umastar.enums.IncidentStatus;
import umastar.enums.IncidentType;
import umastar.enums.NotificationType;
import umastar.enums.Role;
import umastar.enums.StopType;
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

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TripLocationServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-18T10:00:00Z");

    @Mock
    private TripRepository tripRepository;
    @Mock
    private TripLocationLogRepository locationLogRepository;
    @Mock
    private IncidentRepository incidentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;

    private TripLocationServiceImpl service(TrackingProperties props) {
        return new TripLocationServiceImpl(tripRepository, locationLogRepository, incidentRepository,
                userRepository, notificationService, props, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void updateLocationValidatesAuthStateRateLimitAndSelectiveHistoryRecording() {
        UUID driverId = UUID.randomUUID();
        Trip trip = trip(driverId, UUID.randomUUID(), VehicleType.HORSE_TRUCK, TripStatus.PLANNED);
        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));

        UpdateTripLocationRequest req = new UpdateTripLocationRequest(10.0, 106.0, 50.0, 90.0);

        // Unassigned staff -> 403 TRIP_NOT_ASSIGNED_STAFF
        assertEquals(ErrorCode.TRIP_NOT_ASSIGNED_STAFF,
                assertThrows(AppException.class, () -> service(new TrackingProperties())
                        .updateLocation(UUID.randomUUID(), trip.getId(), req)).getErrorCode());

        // Not DEPARTED/IN_TRANSIT -> 409 TRIP_NOT_IN_PROGRESS
        assertEquals(ErrorCode.TRIP_NOT_IN_PROGRESS,
                assertThrows(AppException.class, () -> service(new TrackingProperties())
                        .updateLocation(driverId, trip.getId(), req)).getErrorCode());

        // Too frequent update (< 10s) -> 429 TOO_MANY_REQUESTS
        trip.setStatus(TripStatus.IN_TRANSIT);
        trip.setLastLocationAt(NOW.minusSeconds(5));
        assertEquals(ErrorCode.TOO_MANY_REQUESTS,
                assertThrows(AppException.class, () -> service(new TrackingProperties())
                        .updateLocation(driverId, trip.getId(), req)).getErrorCode());

        // Small move (< 100m) and short interval (< 60s) -> updates trip location, skips TripLocationLog
        trip.setLastLocationAt(NOW.minusSeconds(15));
        TripLocationLog recentSaved = new TripLocationLog();
        recentSaved.setLatitude(10.0);
        recentSaved.setLongitude(106.0);
        recentSaved.setRecordedAt(NOW.minusSeconds(20));
        when(locationLogRepository.findFirstByTripIdOrderByRecordedAtDesc(trip.getId()))
                .thenReturn(Optional.of(recentSaved));

        TripLocationResponse skippedHistory = service(new TrackingProperties())
                .updateLocation(driverId, trip.getId(), new UpdateTripLocationRequest(10.0001, 106.0001, 45.0, 90.0));
        assertFalse(skippedHistory.historyRecorded());
        assertTrue(skippedHistory.alerts().isEmpty());
        verify(tripRepository).updateLocation(trip.getId(), 10.0001, 106.0001, NOW);
        verify(locationLogRepository, never()).save(any(TripLocationLog.class));

        // Long enough interval (>= 60s) -> saves TripLocationLog
        recentSaved.setRecordedAt(NOW.minusSeconds(60));
        TripLocationResponse savedHistory = service(new TrackingProperties())
                .updateLocation(driverId, trip.getId(), new UpdateTripLocationRequest(10.0001, 106.0001, 0.0, null));
        assertTrue(savedHistory.historyRecorded());
        verify(locationLogRepository).save(any(TripLocationLog.class));
    }

    @Test
    void detectsRouteDeviationAndUnexpectedStopWithGeofenceAirStallAndCooldownGuards() {
        UUID driverId = UUID.randomUUID();
        UUID coordId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();

        // Route runs along equator from (0.0, 0.0) to (0.0, 2.0)
        Trip trip = trip(driverId, coordId, VehicleType.HORSE_TRUCK, TripStatus.IN_TRANSIT);
        TripStop origin = stop(trip, 1, StopType.ORIGIN, 0.0, 0.0);
        TripStop dest = stop(trip, 2, StopType.DESTINATION, 0.0, 2.0);
        trip.getStops().addAll(List.of(origin, dest));

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));
        when(locationLogRepository.findFirstByTripIdOrderByRecordedAtDesc(trip.getId())).thenReturn(Optional.empty());
        when(userRepository.findIdsByRoleAndStatus(Role.LOGISTICS_MANAGER, UserStatus.ACTIVE))
                .thenReturn(List.of(managerId));

        // Position (0.5, 1.0) is ~55.6 km off route (> 30 km threshold) and outside stop geofence;
        // continuous stationary history over past 15 min -> raises BOTH ROUTE_DEVIATION & UNEXPECTED_STOP
        TripLocationLog oldLog = new TripLocationLog();
        oldLog.setLatitude(0.5);
        oldLog.setLongitude(1.0);
        oldLog.setRecordedAt(NOW.minusSeconds(15 * 60));
        TripLocationLog midLog = new TripLocationLog();
        midLog.setLatitude(0.5002);
        midLog.setLongitude(1.0002);
        midLog.setRecordedAt(NOW.minusSeconds(5 * 60));
        when(locationLogRepository.findByTripIdAndRecordedAtGreaterThanEqualOrderByRecordedAtAsc(
                eq(trip.getId()), eq(NOW.minusSeconds(15 * 60))))
                .thenReturn(List.of(oldLog, midLog));
        when(incidentRepository.existsActiveOrRecent(eq(trip.getId()), any(), any(), any())).thenReturn(false);

        TripLocationResponse alerted = service(new TrackingProperties())
                .updateLocation(driverId, trip.getId(), new UpdateTripLocationRequest(0.5, 1.0, 0.0, 0.0));
        assertTrue(alerted.historyRecorded());
        assertEquals(List.of(IncidentType.ROUTE_DEVIATION, IncidentType.UNEXPECTED_STOP), alerted.alerts());

        ArgumentCaptor<Incident> incidentCaptor = ArgumentCaptor.forClass(Incident.class);
        verify(incidentRepository, org.mockito.Mockito.times(2)).save(incidentCaptor.capture());
        assertEquals(IncidentStatus.OPEN, incidentCaptor.getValue().getStatus());
        verify(notificationService, org.mockito.Mockito.times(2)).notifyUsers(
                eq(List.of(coordId, managerId)), eq(NotificationType.INCIDENT_ALERT),
                anyString(), anyString(), eq(trip.getOrder().getId()), eq(trip.getId()));

        // Cooldown / open incident active -> suppresses duplicate alerts
        when(incidentRepository.existsActiveOrRecent(eq(trip.getId()), any(), any(), any())).thenReturn(true);
        TripLocationResponse suppressed = service(new TrackingProperties())
                .updateLocation(driverId, trip.getId(), new UpdateTripLocationRequest(0.5, 1.0, 0.0, 0.0));
        assertTrue(suppressed.alerts().isEmpty());

        // AIR_STALL -> never raises ROUTE_DEVIATION / UNEXPECTED_STOP even far off route
        trip.getVehicle().setVehicleType(VehicleType.AIR_STALL);
        TripLocationResponse airStall = service(new TrackingProperties())
                .updateLocation(driverId, trip.getId(), new UpdateTripLocationRequest(0.5, 1.0, 800.0, 90.0));
        assertTrue(airStall.alerts().isEmpty());
    }

    private static Trip trip(UUID staffId, UUID coordId, VehicleType vehicleType, TripStatus status) {
        User coord = new User();
        coord.setId(coordId);
        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode("ORD-GPS-1");
        order.setCoordinator(coord);

        Vehicle vehicle = new Vehicle();
        vehicle.setId(UUID.randomUUID());
        vehicle.setVehicleType(vehicleType);
        vehicle.setCodeOrPlate("51G-11111");

        Trip trip = new Trip();
        trip.setId(UUID.randomUUID());
        trip.setOrder(order);
        trip.setVehicle(vehicle);
        trip.setSequenceNo(1);
        trip.setStatus(status);

        User staff = new User();
        staff.setId(staffId);
        TripAssignment a = new TripAssignment();
        a.setTrip(trip);
        a.setUser(staff);
        a.setAssignmentRole(AssignmentRole.DRIVER);
        trip.getAssignments().add(a);
        return trip;
    }

    private static TripStop stop(Trip trip, int seq, StopType type, double lat, double lng) {
        TripStop s = new TripStop();
        s.setId(UUID.randomUUID());
        s.setTrip(trip);
        s.setSequenceNo(seq);
        s.setStopType(type);
        s.setLatitude(lat);
        s.setLongitude(lng);
        return s;
    }
}

