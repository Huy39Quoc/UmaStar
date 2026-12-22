package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.dto.request.CreateRouteChangeRequest;
import umastar.dto.request.DecideRouteChangeRequest;
import umastar.dto.response.RouteChangeResponse;
import umastar.entity.Customer;
import umastar.entity.Incident;
import umastar.entity.RouteChangeRequest;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.TripStop;
import umastar.entity.User;
import umastar.enums.AssignmentRole;
import umastar.enums.ChangeRequestStatus;
import umastar.enums.IncidentStatus;
import umastar.enums.NotificationType;
import umastar.enums.Role;
import umastar.enums.StopType;
import umastar.enums.TripStatus;
import umastar.enums.UserStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.RouteChangeMapper;
import umastar.repository.IncidentRepository;
import umastar.repository.RouteChangeRequestRepository;
import umastar.repository.TripRepository;
import umastar.repository.UserRepository;
import umastar.service.NotificationService;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RouteChangeServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-19T14:00:00Z");

    @Mock
    private IncidentRepository incidentRepository;
    @Mock
    private RouteChangeRequestRepository routeChangeRepository;
    @Mock
    private TripRepository tripRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;

    private RouteChangeServiceImpl service() {
        return new RouteChangeServiceImpl(
                incidentRepository,
                routeChangeRepository,
                tripRepository,
                userRepository,
                new RouteChangeMapper(),
                notificationService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void proposeRouteChangeCapturesOldRouteAndEnforcesPendingLimitAndEta() {
        UUID coordId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();
        Trip trip = trip(coordId, UUID.randomUUID(), UUID.randomUUID(), TripStatus.IN_TRANSIT);
        Incident incident = new Incident();
        incident.setId(UUID.randomUUID());
        incident.setTrip(trip);
        incident.setStatus(IncidentStatus.RESOLVED);

        when(incidentRepository.findWithDetailsById(incident.getId())).thenReturn(Optional.of(incident));

        // 1. Resolved incident -> 409 ROUTE_CHANGE_INCIDENT_CLOSED
        assertEquals(ErrorCode.ROUTE_CHANGE_INCIDENT_CLOSED,
                assertThrows(AppException.class, () -> service().proposeRouteChange(coordId, incident.getId(),
                        new CreateRouteChangeRequest("Đổi đường", "Đi đường tránh", BigDecimal.TEN, NOW.plus(2, ChronoUnit.HOURS))))
                        .getErrorCode());

        // 2. Past newEta -> 400 ROUTE_CHANGE_INVALID
        incident.setStatus(IncidentStatus.HANDLING);
        when(tripRepository.lockById(trip.getId())).thenReturn(Optional.of(trip));
        assertEquals(ErrorCode.ROUTE_CHANGE_INVALID,
                assertThrows(AppException.class, () -> service().proposeRouteChange(coordId, incident.getId(),
                        new CreateRouteChangeRequest("Đổi đường", "Đi đường tránh", BigDecimal.ZERO, NOW.minusSeconds(60))))
                        .getErrorCode());

        // 3. Existing PENDING request on trip -> 409 ROUTE_CHANGE_ALREADY_PENDING
        when(routeChangeRepository.existsByTripIdAndStatus(trip.getId(), ChangeRequestStatus.PENDING)).thenReturn(true);
        assertEquals(ErrorCode.ROUTE_CHANGE_ALREADY_PENDING,
                assertThrows(AppException.class, () -> service().proposeRouteChange(coordId, incident.getId(),
                        new CreateRouteChangeRequest("Đổi đường", "Đi đường tránh", BigDecimal.ZERO, NOW.plus(2, ChronoUnit.HOURS))))
                        .getErrorCode());

        // 4. Success -> oldRouteSummary captures stops + ETA, notifies active managers
        when(routeChangeRepository.existsByTripIdAndStatus(trip.getId(), ChangeRequestStatus.PENDING)).thenReturn(false);
        when(userRepository.findIdsByRoleAndStatus(Role.LOGISTICS_MANAGER, UserStatus.ACTIVE)).thenReturn(List.of(managerId));
        when(routeChangeRepository.save(any())).thenAnswer(inv -> {
            RouteChangeRequest saved = inv.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        RouteChangeResponse res = service().proposeRouteChange(coordId, incident.getId(),
                new CreateRouteChangeRequest("Tắc đường cao tốc", "Chuyển hướng QL1A", null, NOW.plus(3, ChronoUnit.HOURS)));

        assertEquals(ChangeRequestStatus.PENDING, res.status());
        assertEquals(BigDecimal.ZERO, res.extraCost());
        assertTrue(res.oldRouteSummary().contains("Chuồng A → Trường Đua B"));
        verify(notificationService).notifyUsers(eq(List.of(managerId)), eq(NotificationType.ROUTE_CHANGE),
                any(), any(), eq(trip.getOrder().getId()), eq(trip.getId()));
    }

    @Test
    @SuppressWarnings("unchecked")
    void approveUpdatesTripAndDestinationEtaAndRejectRequiresDecisionNote() {
        UUID coordId = UUID.randomUUID();
        UUID custUserId = UUID.randomUUID();
        UUID driverId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();

        Trip trip = trip(coordId, custUserId, driverId, TripStatus.IN_TRANSIT);
        Instant newEta = NOW.plus(6, ChronoUnit.HOURS);

        RouteChangeRequest req = new RouteChangeRequest();
        req.setId(UUID.randomUUID());
        req.setTrip(trip);
        req.setReason("Mưa lớn");
        req.setNewRouteSummary("Đi đường vòng");
        req.setExtraCost(new BigDecimal("150.00"));
        req.setNewEta(newEta);
        req.setRequestedBy(trip.getOrder().getCoordinator());
        req.setStatus(ChangeRequestStatus.PENDING);

        User manager = new User();
        manager.setId(managerId);
        manager.setFullName("Manager A");

        when(routeChangeRepository.lockById(req.getId())).thenReturn(Optional.of(req));

        // 1. Reject without decisionNote -> 400
        assertEquals(ErrorCode.ROUTE_CHANGE_DECISION_NOTE_REQUIRED,
                assertThrows(AppException.class, () -> service().reject(
                        managerId, req.getId(), new DecideRouteChangeRequest("   ")))
                        .getErrorCode());

        // 2. Approve updates trip.plannedEnd, destination.plannedArrival, and notifies Coord + Customer + Driver
        when(userRepository.getReferenceById(managerId)).thenReturn(manager);
        when(tripRepository.saveAndFlush(trip)).thenReturn(trip);
        when(routeChangeRepository.saveAndFlush(req)).thenReturn(req);

        RouteChangeResponse approved = service().approve(managerId, req.getId(), new DecideRouteChangeRequest("Đồng ý"));
        assertEquals(ChangeRequestStatus.APPROVED, approved.status());
        assertEquals(newEta, trip.getPlannedEnd());
        assertEquals(newEta, trip.getStops().get(1).getPlannedArrival());

        ArgumentCaptor<Collection<UUID>> recipients = ArgumentCaptor.forClass(Collection.class);
        verify(notificationService).notifyUsers(recipients.capture(), eq(NotificationType.ROUTE_CHANGE),
                any(), any(), eq(trip.getOrder().getId()), eq(trip.getId()));
        assertTrue(recipients.getValue().containsAll(List.of(coordId, custUserId, driverId)));
    }

    private static Trip trip(UUID coordId, UUID custUserId, UUID driverId, TripStatus status) {
        User coord = new User();
        coord.setId(coordId);
        coord.setFullName("Coord A");

        User custUser = new User();
        custUser.setId(custUserId);
        Customer customer = new Customer();
        customer.setId(UUID.randomUUID());
        customer.setUser(custUser);

        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode("ORD-RC-01");
        order.setCoordinator(coord);
        order.setCustomer(customer);

        Trip trip = new Trip();
        trip.setId(UUID.randomUUID());
        trip.setOrder(order);
        trip.setSequenceNo(1);
        trip.setStatus(status);
        trip.setPlannedEnd(NOW.plus(4, ChronoUnit.HOURS));

        TripStop origin = new TripStop();
        origin.setSequenceNo(1);
        origin.setStopType(StopType.ORIGIN);
        origin.setLocationName("Chuồng A");
        TripStop dest = new TripStop();
        dest.setSequenceNo(2);
        dest.setStopType(StopType.DESTINATION);
        dest.setLocationName("Trường Đua B");
        dest.setPlannedArrival(NOW.plus(4, ChronoUnit.HOURS));
        dest.setPlannedDeparture(NOW.plus(4, ChronoUnit.HOURS));
        trip.getStops().add(origin);
        trip.getStops().add(dest);

        User driver = new User();
        driver.setId(driverId);
        TripAssignment assignment = new TripAssignment();
        assignment.setTrip(trip);
        assignment.setUser(driver);
        assignment.setAssignmentRole(AssignmentRole.DRIVER);
        trip.getAssignments().add(assignment);
        return trip;
    }
}

