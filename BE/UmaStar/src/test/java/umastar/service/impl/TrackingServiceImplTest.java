package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import umastar.dto.response.OrderTrackingResponse;
import umastar.dto.response.TripTrackingResponse;
import umastar.entity.Customer;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.TripLocationLog;
import umastar.entity.User;
import umastar.entity.Vehicle;
import umastar.enums.AssignmentRole;
import umastar.enums.IncidentStatus;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.TripStatus;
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

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrackingServiceImplTest {

    private static final Instant T0 = Instant.parse("2026-12-19T08:00:00Z");

    @Mock
    private TripRepository tripRepository;
    @Mock
    private TransportOrderRepository orderRepository;
    @Mock
    private TripStatusLogRepository statusLogRepository;
    @Mock
    private TripLocationLogRepository locationLogRepository;
    @Mock
    private IncidentRepository incidentRepository;
    @Mock
    private HorseConditionLogRepository horseConditionRepository;

    private TrackingServiceImpl service() {
        return new TrackingServiceImpl(
                tripRepository,
                orderRepository,
                statusLogRepository,
                locationLogRepository,
                incidentRepository,
                horseConditionRepository,
                new TripStopMapper(),
                new TripStatusLogMapper(),
                new HorseConditionMapper(),
                new TrackingMapper());
    }

    @Test
    void getTripTrackingTruncatesOverMaxPathAndSupportsSinceAndRbac() {
        UUID driverId = UUID.randomUUID();
        UUID coordId = UUID.randomUUID();
        UUID custUserId = UUID.randomUUID();
        TransportOrder order = order(coordId, custUserId);
        Trip trip = trip(order, 1, driverId, TripStatus.IN_TRANSIT);

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));

        // 1. RBAC checks
        assertEquals(ErrorCode.TRIP_NOT_FOUND,
                assertThrows(AppException.class, () -> service().getTripTracking(
                        UUID.randomUUID(), Role.CUSTOMER, trip.getId(), null)).getErrorCode());
        assertEquals(ErrorCode.TRIP_NOT_ASSIGNED_COORDINATOR,
                assertThrows(AppException.class, () -> service().getTripTracking(
                        UUID.randomUUID(), Role.FLEET_COORDINATOR, trip.getId(), null)).getErrorCode());
        assertEquals(ErrorCode.TRIP_NOT_ASSIGNED_STAFF,
                assertThrows(AppException.class, () -> service().getTripTracking(
                        UUID.randomUUID(), Role.DRIVER, trip.getId(), null)).getErrorCode());

        // 2. Path > 2000 -> truncated = true, returns 2000 newest reversed into ASC order
        when(statusLogRepository.findByTripIdOrderByReportedAtAsc(trip.getId())).thenReturn(List.of());
        when(incidentRepository.findByTripIdAndStatusInOrderByReportedAtDesc(
                eq(trip.getId()), eq(Set.of(IncidentStatus.OPEN, IncidentStatus.HANDLING))))
                .thenReturn(List.of());
        when(horseConditionRepository.findLatestPerHorse(trip.getId())).thenReturn(List.of());

        List<TripLocationLog> descOverLimit = new ArrayList<>();
        for (int i = TrackingServiceImpl.MAX_PATH_POINTS; i >= 0; i--) {
            descOverLimit.add(point(trip, 35.0 + i * 0.0001, 139.0, T0.plusSeconds(i * 10L)));
        }
        when(locationLogRepository.findByTripIdOrderByRecordedAtDesc(
                trip.getId(), PageRequest.of(0, TrackingServiceImpl.MAX_PATH_POINTS + 1)))
                .thenReturn(descOverLimit);

        TripTrackingResponse full = service().getTripTracking(custUserId, Role.CUSTOMER, trip.getId(), null);
        assertTrue(full.pathTruncated());
        assertEquals(TrackingServiceImpl.MAX_PATH_POINTS, full.path().size());
        // Oldest of the 2000 kept points is index 1 (t = 10s), newest is index 2000
        assertEquals(T0.plusSeconds(10), full.path().get(0).recordedAt());
        assertEquals(T0.plusSeconds(TrackingServiceImpl.MAX_PATH_POINTS * 10L),
                full.path().get(TrackingServiceImpl.MAX_PATH_POINTS - 1).recordedAt());

        // 3. Incremental polling via `since`
        Instant since = T0.plusSeconds(100);
        when(locationLogRepository.findByTripIdAndRecordedAtGreaterThanEqualOrderByRecordedAtAsc(trip.getId(), since))
                .thenReturn(List.of(point(trip, 35.5, 139.5, since)));

        TripTrackingResponse delta = service().getTripTracking(driverId, Role.DRIVER, trip.getId(), since);
        assertFalse(delta.pathTruncated());
        assertEquals(1, delta.path().size());
        assertEquals(since, delta.path().get(0).recordedAt());
        verify(locationLogRepository).findByTripIdAndRecordedAtGreaterThanEqualOrderByRecordedAtAsc(trip.getId(), since);
    }

    @Test
    void getOrderTrackingFiltersDriverLegsAndValidatesOrderAccess() {
        UUID coordId = UUID.randomUUID();
        UUID custUserId = UUID.randomUUID();
        UUID driver1Id = UUID.randomUUID();
        UUID driver2Id = UUID.randomUUID();

        TransportOrder order = order(coordId, custUserId);
        Trip leg1 = trip(order, 1, driver1Id, TripStatus.DELIVERED);
        Trip leg2 = trip(order, 2, driver2Id, TripStatus.IN_TRANSIT);

        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        // 1. Other customer -> ORDER_NOT_FOUND
        assertEquals(ErrorCode.ORDER_NOT_FOUND,
                assertThrows(AppException.class, () -> service().getOrderTracking(
                        UUID.randomUUID(), Role.CUSTOMER, order.getId())).getErrorCode());

        // 2. Other coordinator -> TRIP_NOT_ASSIGNED_COORDINATOR
        assertEquals(ErrorCode.TRIP_NOT_ASSIGNED_COORDINATOR,
                assertThrows(AppException.class, () -> service().getOrderTracking(
                        UUID.randomUUID(), Role.FLEET_COORDINATOR, order.getId())).getErrorCode());

        when(tripRepository.findByOrderIdOrderBySequenceNoAsc(order.getId())).thenReturn(List.of(leg1, leg2));

        // 3. Unassigned driver -> TRIP_NOT_ASSIGNED_STAFF
        assertEquals(ErrorCode.TRIP_NOT_ASSIGNED_STAFF,
                assertThrows(AppException.class, () -> service().getOrderTracking(
                        UUID.randomUUID(), Role.DRIVER, order.getId())).getErrorCode());

        when(statusLogRepository.findByTripIdOrderByReportedAtAsc(any())).thenReturn(List.of());
        when(incidentRepository.findByTripIdAndStatusInOrderByReportedAtDesc(any(), any())).thenReturn(List.of());
        when(horseConditionRepository.findLatestPerHorse(any())).thenReturn(List.of());
        when(locationLogRepository.findByTripIdOrderByRecordedAtDesc(any(), any())).thenReturn(List.of());

        // 4. Driver 2 sees only leg 2
        OrderTrackingResponse driverView = service().getOrderTracking(driver2Id, Role.DRIVER, order.getId());
        assertEquals(1, driverView.trips().size());
        assertEquals(2, driverView.trips().get(0).sequenceNo());

        // 5. Manager sees both legs in sequence order
        OrderTrackingResponse managerView = service().getOrderTracking(UUID.randomUUID(), Role.LOGISTICS_MANAGER, order.getId());
        assertEquals(2, managerView.trips().size());
        assertEquals(1, managerView.trips().get(0).sequenceNo());
        assertEquals(2, managerView.trips().get(1).sequenceNo());
    }

    private static TransportOrder order(UUID coordId, UUID custUserId) {
        User coord = new User();
        coord.setId(coordId);
        coord.setRole(Role.FLEET_COORDINATOR);

        User custUser = new User();
        custUser.setId(custUserId);
        custUser.setRole(Role.CUSTOMER);

        Customer customer = new Customer();
        customer.setId(UUID.randomUUID());
        customer.setUser(custUser);

        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode("ORD-TRK-01");
        order.setStatus(OrderStatus.IN_TRANSIT);
        order.setCoordinator(coord);
        order.setCustomer(customer);
        return order;
    }

    private static Trip trip(TransportOrder order, int seq, UUID driverId, TripStatus status) {
        Vehicle v = new Vehicle();
        v.setId(UUID.randomUUID());
        v.setCodeOrPlate("TRK-51A-" + seq);

        Trip trip = new Trip();
        trip.setId(UUID.randomUUID());
        trip.setOrder(order);
        trip.setVehicle(v);
        trip.setSequenceNo(seq);
        trip.setStatus(status);

        User driver = new User();
        driver.setId(driverId);
        driver.setRole(Role.DRIVER);

        TripAssignment assignment = new TripAssignment();
        assignment.setTrip(trip);
        assignment.setUser(driver);
        assignment.setAssignmentRole(AssignmentRole.DRIVER);
        trip.getAssignments().add(assignment);
        return trip;
    }

    private static TripLocationLog point(Trip trip, double lat, double lng, Instant recordedAt) {
        TripLocationLog log = new TripLocationLog();
        log.setTrip(trip);
        log.setLatitude(lat);
        log.setLongitude(lng);
        log.setSpeedKmh(65.0);
        log.setHeading(90.0);
        log.setRecordedAt(recordedAt);
        return log;
    }
}

