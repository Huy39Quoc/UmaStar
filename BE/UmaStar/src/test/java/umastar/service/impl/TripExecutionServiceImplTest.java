package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.config.CloudinaryProperties;
import umastar.dto.request.CreateTripStatusLogRequest;
import umastar.dto.response.TripResponse;
import umastar.dto.response.TripStatusLogResponse;
import umastar.entity.Customer;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.TripStatusLog;
import umastar.entity.TripStop;
import umastar.entity.User;
import umastar.entity.Vehicle;
import umastar.enums.AssignmentRole;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.StopStatus;
import umastar.enums.StopType;
import umastar.enums.TripLogStatus;
import umastar.enums.TripStatus;
import umastar.enums.VehicleStatus;
import umastar.enums.VehicleType;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.TripMapper;
import umastar.mapper.TripStatusLogMapper;
import umastar.repository.TripRepository;
import umastar.repository.TripStatusLogRepository;
import umastar.service.NotificationService;
import umastar.storage.StoredImageUrlPolicy;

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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TripExecutionServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-17T12:00:00Z");

    @Mock
    private TripRepository tripRepository;
    @Mock
    private TripStatusLogRepository statusLogRepository;
    @Mock
    private NotificationService notificationService;

    private TripExecutionServiceImpl service() {
        return new TripExecutionServiceImpl(tripRepository, statusLogRepository, new TripMapper(),
                new TripStatusLogMapper(), new StoredImageUrlPolicy("local", new CloudinaryProperties()),
                notificationService, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void startTripValidatesStaffStateConfirmedOrderVehicleAndWritesDepartureState() {
        UUID driverId = UUID.randomUUID();
        UUID coordId = UUID.randomUUID();
        UUID custUserId = UUID.randomUUID();

        Trip trip = trip(driverId, coordId, custUserId, TripStatus.PLANNED, false,
                OrderStatus.DOC_PROCESSING, VehicleStatus.MAINTENANCE);
        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));

        // 1. Unassigned staff -> 403 TRIP_NOT_ASSIGNED_STAFF
        assertEquals(ErrorCode.TRIP_NOT_ASSIGNED_STAFF,
                assertThrows(AppException.class, () -> service().startTrip(UUID.randomUUID(), trip.getId()))
                        .getErrorCode());

        // 2. Unconfirmed trip -> 409 TRIP_NOT_CONFIRMED
        assertEquals(ErrorCode.TRIP_NOT_CONFIRMED,
                assertThrows(AppException.class, () -> service().startTrip(driverId, trip.getId()))
                        .getErrorCode());

        // 3. Order DOC_PROCESSING -> 409 TRIP_ORDER_NOT_READY
        trip.setConfirmed(true);
        assertEquals(ErrorCode.TRIP_ORDER_NOT_READY,
                assertThrows(AppException.class, () -> service().startTrip(driverId, trip.getId()))
                        .getErrorCode());

        // 4. Vehicle not AVAILABLE -> 409 TRIP_VEHICLE_UNAVAILABLE
        trip.getOrder().setStatus(OrderStatus.READY);
        assertEquals(ErrorCode.TRIP_VEHICLE_UNAVAILABLE,
                assertThrows(AppException.class, () -> service().startTrip(driverId, trip.getId()))
                        .getErrorCode());

        // 5. Success -> DEPARTED, vehicle IN_USE, order IN_TRANSIT, ORIGIN stop ARRIVED, status log & notifications
        trip.getVehicle().setStatus(VehicleStatus.AVAILABLE);
        when(tripRepository.saveAndFlush(trip)).thenReturn(trip);

        TripResponse started = service().startTrip(driverId, trip.getId());
        assertEquals(TripStatus.DEPARTED, started.status());
        assertEquals(NOW, started.actualStart());
        assertEquals(VehicleStatus.IN_USE, trip.getVehicle().getStatus());
        assertEquals(OrderStatus.IN_TRANSIT, trip.getOrder().getStatus());

        TripStop origin = trip.getStops().get(0);
        assertEquals(StopStatus.ARRIVED, origin.getStatus());
        assertEquals(NOW, origin.getActualArrival());
        assertEquals(NOW, origin.getActualDeparture());

        ArgumentCaptor<TripStatusLog> logCaptor = ArgumentCaptor.forClass(TripStatusLog.class);
        verify(statusLogRepository).save(logCaptor.capture());
        TripStatusLog savedLog = logCaptor.getValue();
        assertEquals(TripLogStatus.DEPARTED, savedLog.getStatus());
        assertEquals(origin, savedLog.getStop());
        assertEquals(35.67, savedLog.getLatitude());
        assertEquals(139.65, savedLog.getLongitude());
        assertFalse(savedLog.isManual());
        assertEquals(NOW, savedLog.getReportedAt());

        verify(notificationService).notifyUsers(eq(List.of(coordId, custUserId)), eq(NotificationType.STATUS_UPDATE),
                anyString(), anyString(), eq(trip.getOrder().getId()), eq(trip.getId()));

        // 6. Calling startTrip again -> 409 TRIP_INVALID_STATUS_TRANSITION
        assertEquals(ErrorCode.TRIP_INVALID_STATUS_TRANSITION,
                assertThrows(AppException.class, () -> service().startTrip(driverId, trip.getId()))
                        .getErrorCode());
    }

    @Test
    void startTripAllowsSecondLegWhenOrderIsAlreadyInTransit() {
        UUID escortId = UUID.randomUUID();
        Trip secondLeg = trip(escortId, UUID.randomUUID(), UUID.randomUUID(),
                TripStatus.PLANNED, true, OrderStatus.IN_TRANSIT, VehicleStatus.AVAILABLE);
        secondLeg.setSequenceNo(2);
        secondLeg.getAssignments().get(0).setAssignmentRole(AssignmentRole.ESCORT);

        when(tripRepository.findWithDetailsById(secondLeg.getId())).thenReturn(Optional.of(secondLeg));
        when(tripRepository.saveAndFlush(secondLeg)).thenReturn(secondLeg);

        TripResponse response = service().startTrip(escortId, secondLeg.getId());
        assertEquals(TripStatus.DEPARTED, response.status());
        assertEquals(OrderStatus.IN_TRANSIT, secondLeg.getOrder().getStatus());
    }

    @Test
    void reportStatusLogValidatesPermissionsOrderingTimePhotoAndTransitionsTripToInTransit() {
        UUID driverId = UUID.randomUUID();
        UUID coordId = UUID.randomUUID();
        Trip trip = trip(driverId, coordId, UUID.randomUUID(), TripStatus.PLANNED, true,
                OrderStatus.IN_TRANSIT, VehicleStatus.IN_USE);
        TripStop origin = trip.getStops().get(0);
        origin.setStatus(StopStatus.ARRIVED);
        origin.setActualArrival(NOW.minusSeconds(7200));

        TripStop customs = stop(UUID.randomUUID(), trip, 2, StopType.CUSTOMS, "Hải quan");
        TripStop dest = stop(UUID.randomUUID(), trip, 3, StopType.DESTINATION, "Trường đua");
        trip.getStops().addAll(List.of(customs, dest));

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));

        // 1. Not DEPARTED/IN_TRANSIT -> 409 TRIP_NOT_IN_PROGRESS
        assertEquals(ErrorCode.TRIP_NOT_IN_PROGRESS,
                assertThrows(AppException.class, () -> service().reportStatusLog(driverId, Role.DRIVER, trip.getId(),
                        new CreateTripStatusLogRequest(customs.getId(), TripLogStatus.ARRIVED_STOP, null, null, null, null, null)))
                        .getErrorCode());

        trip.setStatus(TripStatus.DEPARTED);
        trip.setActualStart(NOW.minusSeconds(7200));

        // 2. Wrong coordinator -> 403 TRIP_NOT_ASSIGNED_COORDINATOR
        assertEquals(ErrorCode.TRIP_NOT_ASSIGNED_COORDINATOR,
                assertThrows(AppException.class, () -> service().reportStatusLog(UUID.randomUUID(), Role.FLEET_COORDINATOR, trip.getId(),
                        new CreateTripStatusLogRequest(customs.getId(), TripLogStatus.ARRIVED_STOP, null, null, null, null, null)))
                        .getErrorCode());

        // 3. Disallowed status DELIVERED -> 400 TRIP_STATUS_LOG_INVALID
        assertEquals(ErrorCode.TRIP_STATUS_LOG_INVALID,
                assertThrows(AppException.class, () -> service().reportStatusLog(driverId, Role.DRIVER, trip.getId(),
                        new CreateTripStatusLogRequest(dest.getId(), TripLogStatus.DELIVERED, null, null, null, null, null)))
                        .getErrorCode());

        // 4. Out-of-order stop (DESTINATION before PENDING CUSTOMS) -> 409 TRIP_STOP_OUT_OF_ORDER
        assertEquals(ErrorCode.TRIP_STOP_OUT_OF_ORDER,
                assertThrows(AppException.class, () -> service().reportStatusLog(driverId, Role.DRIVER, trip.getId(),
                        new CreateTripStatusLogRequest(dest.getId(), TripLogStatus.ARRIVED_STOP, null, null, null, null, null)))
                        .getErrorCode());

        // 5. Invalid photoUrl -> 400 TRIP_STATUS_LOG_INVALID
        assertEquals(ErrorCode.TRIP_STATUS_LOG_INVALID,
                assertThrows(AppException.class, () -> service().reportStatusLog(driverId, Role.DRIVER, trip.getId(),
                        new CreateTripStatusLogRequest(customs.getId(), TripLogStatus.ARRIVED_STOP, null, null, null,
                                "https://evil.example/a.png", null)))
                        .getErrorCode());

        // 6. Future reportedAt > 5m -> 400 TRIP_STATUS_LOG_INVALID
        assertEquals(ErrorCode.TRIP_STATUS_LOG_INVALID,
                assertThrows(AppException.class, () -> service().reportStatusLog(driverId, Role.DRIVER, trip.getId(),
                        new CreateTripStatusLogRequest(customs.getId(), TripLogStatus.ARRIVED_STOP, NOW.plusSeconds(360), null, null, null, null)))
                        .getErrorCode());

        // 7. Arrive at CUSTOMS -> transitions DEPARTED -> IN_TRANSIT, manual=false
        when(tripRepository.saveAndFlush(trip)).thenReturn(trip);
        when(statusLogRepository.save(any(TripStatusLog.class))).thenAnswer(inv -> {
            TripStatusLog saved = inv.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        Instant arrivedCustomsAt = NOW.minusSeconds(1800);
        TripStatusLogResponse arrivedCustoms = service().reportStatusLog(driverId, Role.DRIVER, trip.getId(),
                new CreateTripStatusLogRequest(customs.getId(), TripLogStatus.ARRIVED_STOP, arrivedCustomsAt,
                        35.70, 139.80, "images/2026/12/11111111-1111-1111-1111-111111111111.jpg", "Đã tới cửa khẩu"));
        assertEquals(StopStatus.ARRIVED, arrivedCustoms.stopStatus());
        assertEquals(TripStatus.IN_TRANSIT, arrivedCustoms.tripStatus());
        assertFalse(arrivedCustoms.manual());

        // 8. Destination arrival before customs arrival -> 400 TRIP_STATUS_LOG_INVALID
        assertEquals(ErrorCode.TRIP_STATUS_LOG_INVALID,
                assertThrows(AppException.class, () -> service().reportStatusLog(driverId, Role.DRIVER, trip.getId(),
                        new CreateTripStatusLogRequest(dest.getId(), TripLogStatus.ARRIVED_STOP,
                                arrivedCustomsAt.minusSeconds(60), null, null, null, null)))
                        .getErrorCode());

        // 9. Duplicate ARRIVED_STOP -> 409 TRIP_STATUS_LOG_DUPLICATE
        assertEquals(ErrorCode.TRIP_STATUS_LOG_DUPLICATE,
                assertThrows(AppException.class, () -> service().reportStatusLog(driverId, Role.DRIVER, trip.getId(),
                        new CreateTripStatusLogRequest(customs.getId(), TripLogStatus.ARRIVED_STOP, null, null, null, null, null)))
                        .getErrorCode());

        // 10. Coordinator reports CUSTOMS_CLEARED on behalf -> manual=true, stop CLEARED
        TripStatusLogResponse cleared = service().reportStatusLog(coordId, Role.FLEET_COORDINATOR, trip.getId(),
                new CreateTripStatusLogRequest(customs.getId(), TripLogStatus.CUSTOMS_CLEARED, NOW,
                        null, null, null, "Hải quan đã duyệt"));
        assertTrue(cleared.manual());
        assertEquals(StopStatus.CLEARED, cleared.stopStatus());
    }

    private static TripStop stop(UUID id, Trip trip, int seq, StopType type, String location) {
        TripStop s = new TripStop();
        s.setId(id);
        s.setTrip(trip);
        s.setSequenceNo(seq);
        s.setStopType(type);
        s.setLocationName(location);
        return s;
    }

    private static Trip trip(UUID staffId, UUID coordId, UUID custUserId, TripStatus status, boolean confirmed,
                             OrderStatus orderStatus, VehicleStatus vehicleStatus) {
        User coord = user(coordId, "Điều Phối A");
        User custUser = user(custUserId, "Khách Hàng A");
        Customer customer = new Customer();
        customer.setId(UUID.randomUUID());
        customer.setUser(custUser);

        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode("ORD-EXEC-1");
        order.setCoordinator(coord);
        order.setCustomer(customer);
        order.setStatus(orderStatus);

        Vehicle vehicle = new Vehicle();
        vehicle.setId(UUID.randomUUID());
        vehicle.setVehicleType(VehicleType.HORSE_TRUCK);
        vehicle.setCodeOrPlate("51C-55555");
        vehicle.setCapacityHorses(4);
        vehicle.setStatus(vehicleStatus);

        Trip trip = new Trip();
        trip.setId(UUID.randomUUID());
        trip.setOrder(order);
        trip.setVehicle(vehicle);
        trip.setSequenceNo(1);
        trip.setStatus(status);
        trip.setConfirmed(confirmed);
        trip.setPlannedStart(NOW.plusSeconds(3600));
        trip.setPlannedEnd(NOW.plusSeconds(14400));

        TripStop origin = new TripStop();
        origin.setId(UUID.randomUUID());
        origin.setTrip(trip);
        origin.setSequenceNo(1);
        origin.setStopType(StopType.ORIGIN);
        origin.setLocationName("Chuồng Xuất Phát");
        origin.setLatitude(35.67);
        origin.setLongitude(139.65);
        trip.getStops().add(origin);

        TripAssignment assignment = new TripAssignment();
        assignment.setId(UUID.randomUUID());
        assignment.setTrip(trip);
        assignment.setUser(user(staffId, "Tài Xế A"));
        assignment.setAssignmentRole(AssignmentRole.DRIVER);
        trip.getAssignments().add(assignment);
        return trip;
    }

    private static User user(UUID id, String name) {
        User u = new User();
        u.setId(id);
        u.setFullName(name);
        return u;
    }
}

