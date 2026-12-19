package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.dto.request.CancelTripRequest;
import umastar.dto.request.CreateTripRequest;
import umastar.dto.response.TripResponse;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.TripStop;
import umastar.entity.User;
import umastar.entity.Vehicle;
import umastar.enums.AssignmentRole;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.enums.StopType;
import umastar.enums.TransportType;
import umastar.enums.TripStatus;
import umastar.enums.UserStatus;
import umastar.enums.VehicleStatus;
import umastar.enums.VehicleType;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.TripMapper;
import umastar.repository.TransportOrderRepository;
import umastar.repository.TripAssignmentRepository;
import umastar.repository.TripRepository;
import umastar.repository.UserRepository;
import umastar.repository.VehicleRepository;
import umastar.service.NotificationService;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TripServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    @Mock
    private TripRepository tripRepository;
    @Mock
    private TripAssignmentRepository assignmentRepository;
    @Mock
    private TransportOrderRepository orderRepository;
    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;

    private TripServiceImpl service() {
        return new TripServiceImpl(tripRepository, assignmentRepository, orderRepository, vehicleRepository, userRepository,
                new TripMapper(), notificationService, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void createTripValidatesCoordinatorOrderStatusScheduleAndVehicle() {
        UUID coordId = UUID.randomUUID();
        User coord = user(coordId, "Điều Phối A");
        TransportOrder order = order(UUID.randomUUID(), coord, OrderStatus.PENDING, 3);
        Vehicle truck = vehicle(UUID.randomUUID(), VehicleStatus.AVAILABLE, 2);

        Instant start = NOW.plus(1, ChronoUnit.DAYS);
        Instant end = NOW.plus(2, ChronoUnit.DAYS);
        CreateTripRequest validReq = new CreateTripRequest(truck.getId(), null, start, end);

        when(orderRepository.findWithDetailsById(order.getId())).thenReturn(Optional.of(order));

        // Wrong coordinator -> 403 TRIP_NOT_ASSIGNED_COORDINATOR
        assertEquals(ErrorCode.TRIP_NOT_ASSIGNED_COORDINATOR,
                assertThrows(AppException.class,
                        () -> service().createTrip(UUID.randomUUID(), order.getId(), validReq)).getErrorCode());

        // Order PENDING -> 409 TRIP_ORDER_NOT_PLANNABLE
        assertEquals(ErrorCode.TRIP_ORDER_NOT_PLANNABLE,
                assertThrows(AppException.class,
                        () -> service().createTrip(coordId, order.getId(), validReq)).getErrorCode());

        // Invalid schedule (past start & end <= start)
        order.setStatus(OrderStatus.DOC_PROCESSING);
        assertEquals(ErrorCode.TRIP_INVALID_SCHEDULE,
                assertThrows(AppException.class,
                        () -> service().createTrip(coordId, order.getId(),
                                new CreateTripRequest(truck.getId(), null, NOW.minusSeconds(60), end)))
                        .getErrorCode());
        assertEquals(ErrorCode.TRIP_INVALID_SCHEDULE,
                assertThrows(AppException.class,
                        () -> service().createTrip(coordId, order.getId(),
                                new CreateTripRequest(truck.getId(), null, start, start)))
                        .getErrorCode());

        // Insufficient vehicle capacity -> 400 TRIP_VEHICLE_CAPACITY_EXCEEDED
        when(vehicleRepository.findById(truck.getId())).thenReturn(Optional.of(truck));
        assertEquals(ErrorCode.TRIP_VEHICLE_CAPACITY_EXCEEDED,
                assertThrows(AppException.class,
                        () -> service().createTrip(coordId, order.getId(), validReq)).getErrorCode());

        // Vehicle unavailable -> 409 TRIP_VEHICLE_UNAVAILABLE
        truck.setCapacityHorses(4);
        truck.setStatus(VehicleStatus.MAINTENANCE);
        assertEquals(ErrorCode.TRIP_VEHICLE_UNAVAILABLE,
                assertThrows(AppException.class,
                        () -> service().createTrip(coordId, order.getId(), validReq)).getErrorCode());

        // Overlapping vehicle trip -> 409 TRIP_VEHICLE_SCHEDULE_CONFLICT
        truck.setStatus(VehicleStatus.AVAILABLE);
        when(tripRepository.existsVehicleTripOverlapping(truck.getId(), TripServiceImpl.ACTIVE_TRIP_STATUSES, start, end))
                .thenReturn(true);
        assertEquals(ErrorCode.TRIP_VEHICLE_SCHEDULE_CONFLICT,
                assertThrows(AppException.class,
                        () -> service().createTrip(coordId, order.getId(), validReq)).getErrorCode());

        // Success -> auto-increments sequenceNo & persists PLANNED unconfirmed trip
        when(tripRepository.existsVehicleTripOverlapping(truck.getId(), TripServiceImpl.ACTIVE_TRIP_STATUSES, start, end))
                .thenReturn(false);
        when(tripRepository.findMaxSequenceNoByOrderId(order.getId())).thenReturn(1);
        when(userRepository.getReferenceById(coordId)).thenReturn(coord);
        when(tripRepository.saveAndFlush(any(Trip.class))).thenAnswer(inv -> {
            Trip t = inv.getArgument(0);
            t.setId(UUID.randomUUID());
            return t;
        });

        TripResponse created = service().createTrip(coordId, order.getId(), validReq);
        assertEquals(2, created.sequenceNo());
        assertEquals(TripStatus.PLANNED, created.status());
        assertFalse(created.confirmed());
        assertEquals("Điều Phối A", created.plannedByName());
    }

    @Test
    void updateTripClearsConfirmationAndCancelTripNotifiesAssignees() {
        UUID coordId = UUID.randomUUID();
        User coord = user(coordId, "Điều Phối A");
        TransportOrder order = order(UUID.randomUUID(), coord, OrderStatus.READY, 2);
        Vehicle v1 = vehicle(UUID.randomUUID(), VehicleStatus.AVAILABLE, 4);
        Vehicle v2 = vehicle(UUID.randomUUID(), VehicleStatus.AVAILABLE, 6);

        Trip trip = new Trip();
        trip.setId(UUID.randomUUID());
        trip.setOrder(order);
        trip.setVehicle(v1);
        trip.setSequenceNo(1);
        trip.setStatus(TripStatus.PLANNED);
        trip.setConfirmed(true);
        trip.setConfirmedAt(NOW.minusSeconds(3600));
        trip.setPlannedBy(coord);

        UUID driverId = UUID.randomUUID();
        TripAssignment assignment = new TripAssignment();
        assignment.setTrip(trip);
        assignment.setUser(user(driverId, "Tài Xế 1"));
        trip.getAssignments().add(assignment);

        Instant newStart = NOW.plus(2, ChronoUnit.DAYS);
        Instant newEnd = NOW.plus(3, ChronoUnit.DAYS);
        CreateTripRequest updateReq = new CreateTripRequest(v2.getId(), "JL-750", newStart, newEnd);

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));
        when(vehicleRepository.findById(v2.getId())).thenReturn(Optional.of(v2));
        when(tripRepository.existsVehicleTripOverlappingExcluding(
                v2.getId(), trip.getId(), TripServiceImpl.ACTIVE_TRIP_STATUSES, newStart, newEnd))
                .thenReturn(false);
        when(tripRepository.saveAndFlush(trip)).thenReturn(trip);

        TripResponse updated = service().updateTrip(coordId, trip.getId(), updateReq);
        assertFalse(updated.confirmed());
        assertNull(updated.confirmedAt());
        assertEquals("JL-750", updated.flightNumber());
        assertEquals(v2.getId(), updated.vehicle().id());

        when(userRepository.getReferenceById(coordId)).thenReturn(coord);
        TripResponse cancelled = service().cancelTrip(coordId, trip.getId(), new CancelTripRequest("Đổi phương án"));
        assertEquals(TripStatus.CANCELLED, cancelled.status());
        verify(notificationService).notifyUsers(eq(List.of(driverId)), eq(NotificationType.ORDER_UPDATE),
                anyString(), eq("Lý do: Đổi phương án"), eq(order.getId()), eq(trip.getId()));

        // Cancelled trip cannot be edited again -> 409 TRIP_NOT_EDITABLE
        assertEquals(ErrorCode.TRIP_NOT_EDITABLE,
                assertThrows(AppException.class, () -> service().updateTrip(coordId, trip.getId(), updateReq))
                        .getErrorCode());
    }

    @Test
    void updateTripRejectsScheduleLeavingStopsOutsideWindow() {
        UUID coordId = UUID.randomUUID();
        User coord = user(coordId, "Điều Phối A");
        TransportOrder order = order(UUID.randomUUID(), coord, OrderStatus.APPROVED, 2);
        Vehicle truck = vehicle(UUID.randomUUID(), VehicleStatus.AVAILABLE, 4);

        Trip trip = new Trip();
        trip.setId(UUID.randomUUID());
        trip.setOrder(order);
        trip.setVehicle(truck);
        trip.setSequenceNo(1);
        trip.setStatus(TripStatus.PLANNED);
        trip.setPlannedBy(coord);

        umastar.entity.TripStop stop = new umastar.entity.TripStop();
        stop.setTrip(trip);
        stop.setSequenceNo(1);
        stop.setPlannedArrival(NOW.plus(2, ChronoUnit.DAYS).plus(2, ChronoUnit.HOURS));
        stop.setPlannedDeparture(NOW.plus(2, ChronoUnit.DAYS).plus(6, ChronoUnit.HOURS));
        trip.getStops().add(stop);

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));

        // New window ends before stop.plannedDeparture
        CreateTripRequest tooShort = new CreateTripRequest(
                truck.getId(), null, NOW.plus(2, ChronoUnit.DAYS), NOW.plus(2, ChronoUnit.DAYS).plus(4, ChronoUnit.HOURS));
        assertEquals(ErrorCode.TRIP_INVALID_SCHEDULE,
                assertThrows(AppException.class, () -> service().updateTrip(coordId, trip.getId(), tooShort))
                        .getErrorCode());

        // New window starts after stop.plannedArrival
        CreateTripRequest tooLate = new CreateTripRequest(
                truck.getId(), null, NOW.plus(2, ChronoUnit.DAYS).plus(3, ChronoUnit.HOURS), NOW.plus(3, ChronoUnit.DAYS));
        assertEquals(ErrorCode.TRIP_INVALID_SCHEDULE,
                assertThrows(AppException.class, () -> service().updateTrip(coordId, trip.getId(), tooLate))
                        .getErrorCode());
    }

    @Test
    void updateTripRejectsScheduleConflictingWithAssignedStaff() {
        UUID coordId = UUID.randomUUID();
        User coord = user(coordId, "Điều Phối A");
        TransportOrder order = order(UUID.randomUUID(), coord, OrderStatus.APPROVED, 2);
        Vehicle truck = vehicle(UUID.randomUUID(), VehicleStatus.AVAILABLE, 4);

        Trip trip = new Trip();
        trip.setId(UUID.randomUUID());
        trip.setOrder(order);
        trip.setVehicle(truck);
        trip.setSequenceNo(1);
        trip.setStatus(TripStatus.PLANNED);
        trip.setPlannedBy(coord);

        UUID driverId = UUID.randomUUID();
        TripAssignment assignment = new TripAssignment();
        assignment.setTrip(trip);
        assignment.setUser(user(driverId, "Tài Xế Bận"));
        trip.getAssignments().add(assignment);

        Instant newStart = NOW.plus(4, ChronoUnit.DAYS);
        Instant newEnd = NOW.plus(5, ChronoUnit.DAYS);
        CreateTripRequest req = new CreateTripRequest(truck.getId(), null, newStart, newEnd);

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));
        when(assignmentRepository.existsUserAssignmentOverlapping(
                driverId, trip.getId(), TripServiceImpl.ACTIVE_TRIP_STATUSES, newStart, newEnd))
                .thenReturn(true);

        assertEquals(ErrorCode.TRIP_ASSIGNEE_SCHEDULE_CONFLICT,
                assertThrows(AppException.class, () -> service().updateTrip(coordId, trip.getId(), req))
                        .getErrorCode());
    }

    @Test
    void confirmTripAggregatesProblemsAllowsAirStallWithoutDriverAndNotifiesAssignees() {
        UUID coordId = UUID.randomUUID();
        User coord = user(coordId, "Điều Phối A");
        TransportOrder order = order(UUID.randomUUID(), coord, OrderStatus.DOC_PROCESSING, 2);
        order.setTransportType(TransportType.INTERNATIONAL);
        Vehicle truck = vehicle(UUID.randomUUID(), VehicleStatus.MAINTENANCE, 1);

        Trip trip = new Trip();
        trip.setId(UUID.randomUUID());
        trip.setOrder(order);
        trip.setVehicle(truck);
        trip.setSequenceNo(1);
        trip.setStatus(TripStatus.PLANNED);
        trip.setPlannedBy(coord);
        trip.setPlannedStart(NOW.minus(1, ChronoUnit.HOURS));
        trip.setPlannedEnd(NOW.plus(1, ChronoUnit.DAYS));

        User inactiveUser = user(UUID.randomUUID(), "Nhân Sự Cũ");
        inactiveUser.setStatus(UserStatus.INACTIVE);
        TripAssignment inactiveAsn = new TripAssignment();
        inactiveAsn.setTrip(trip);
        inactiveAsn.setUser(inactiveUser);
        inactiveAsn.setAssignmentRole(AssignmentRole.DRIVER);
        trip.getAssignments().add(inactiveAsn);

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));

        // Aggregates all problems into TRIP_NOT_CONFIRMABLE (409)
        AppException problemEx = assertThrows(AppException.class,
                () -> service().confirmTrip(coordId, trip.getId()));
        assertEquals(ErrorCode.TRIP_NOT_CONFIRMABLE, problemEx.getErrorCode());
        assertTrue(problemEx.getMessage().contains("quá khứ"));
        assertTrue(problemEx.getMessage().contains("không sẵn sàng"));
        assertTrue(problemEx.getMessage().contains("sức chứa"));
        assertTrue(problemEx.getMessage().contains("ORIGIN"));
        assertTrue(problemEx.getMessage().contains("DESTINATION"));
        assertTrue(problemEx.getMessage().contains("CUSTOMS"));
        assertTrue(problemEx.getMessage().contains("ESCORT"));
        assertTrue(problemEx.getMessage().contains("Nhân Sự Cũ"));

        // Fix to valid AIR_STALL international trip with only ESCORT (no DRIVER required for AIR_STALL)
        truck.setVehicleType(VehicleType.AIR_STALL);
        truck.setStatus(VehicleStatus.AVAILABLE);
        truck.setCapacityHorses(4);
        trip.setPlannedStart(NOW.plus(1, ChronoUnit.DAYS));
        trip.setPlannedEnd(NOW.plus(2, ChronoUnit.DAYS));

        trip.getStops().add(stop(trip, 1, StopType.ORIGIN));
        trip.getStops().add(stop(trip, 2, StopType.CUSTOMS));
        trip.getStops().add(stop(trip, 3, StopType.DESTINATION));

        trip.getAssignments().clear();
        UUID escortId = UUID.randomUUID();
        User escort = user(escortId, "Escort Active");
        escort.setStatus(UserStatus.ACTIVE);
        TripAssignment escortAsn = new TripAssignment();
        escortAsn.setTrip(trip);
        escortAsn.setUser(escort);
        escortAsn.setAssignmentRole(AssignmentRole.ESCORT);
        trip.getAssignments().add(escortAsn);

        when(tripRepository.saveAndFlush(trip)).thenReturn(trip);

        TripResponse confirmed = service().confirmTrip(coordId, trip.getId());
        assertTrue(confirmed.confirmed());
        assertEquals(NOW, confirmed.confirmedAt());
        verify(notificationService).notifyUsers(eq(List.of(escortId)), eq(NotificationType.ORDER_UPDATE),
                anyString(), anyString(), eq(order.getId()), eq(trip.getId()));

        // Duplicate confirm -> 409 TRIP_ALREADY_CONFIRMED
        assertEquals(ErrorCode.TRIP_ALREADY_CONFIRMED,
                assertThrows(AppException.class, () -> service().confirmTrip(coordId, trip.getId()))
                        .getErrorCode());
    }

    private static TripStop stop(Trip trip, int seq, StopType type) {
        TripStop s = new TripStop();
        s.setTrip(trip);
        s.setSequenceNo(seq);
        s.setStopType(type);
        return s;
    }

    private static User user(UUID id, String fullName) {
        User u = new User();
        u.setId(id);
        u.setFullName(fullName);
        return u;
    }

    private static TransportOrder order(UUID id, User coordinator, OrderStatus status, int horseCount) {
        TransportOrder order = new TransportOrder();
        order.setId(id);
        order.setOrderCode("ORD-TRIP-1");
        order.setCoordinator(coordinator);
        order.setStatus(status);
        order.setHorseCount(horseCount);
        return order;
    }

    private static Vehicle vehicle(UUID id, VehicleStatus status, int capacity) {
        Vehicle v = new Vehicle();
        v.setId(id);
        v.setVehicleType(VehicleType.HORSE_TRUCK);
        v.setCodeOrPlate("51C-12345");
        v.setCapacityHorses(capacity);
        v.setStatus(status);
        return v;
    }
}

