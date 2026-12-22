package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.config.CloudinaryProperties;
import umastar.dto.request.CreateIncidentRequest;
import umastar.dto.request.UpdateIncidentStatusRequest;
import umastar.dto.response.IncidentResponse;
import umastar.entity.Customer;
import umastar.entity.Horse;
import umastar.entity.Incident;
import umastar.entity.OrderHorse;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.User;
import umastar.enums.AssignmentRole;
import umastar.enums.IncidentStatus;
import umastar.enums.IncidentType;
import umastar.enums.NotificationType;
import umastar.enums.Role;
import umastar.enums.Severity;
import umastar.enums.TripStatus;
import umastar.enums.UserStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.IncidentMapper;
import umastar.repository.IncidentRepository;
import umastar.repository.OrderHorseRepository;
import umastar.repository.TripRepository;
import umastar.repository.UserRepository;
import umastar.service.NotificationService;
import umastar.storage.StoredImageUrlPolicy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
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
class IncidentServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-19T14:00:00Z");

    @Mock
    private IncidentRepository incidentRepository;
    @Mock
    private TripRepository tripRepository;
    @Mock
    private OrderHorseRepository orderHorseRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;

    private IncidentServiceImpl service() {
        return new IncidentServiceImpl(
                incidentRepository,
                tripRepository,
                orderHorseRepository,
                userRepository,
                new IncidentMapper(),
                new StoredImageUrlPolicy("local", new CloudinaryProperties()),
                notificationService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @SuppressWarnings("unchecked")
    void reportIncidentValidatesAndFallsBackCoordinatesAndNotifiesSevereIncludingCustomer() {
        UUID driverId = UUID.randomUUID();
        UUID coordId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();
        UUID custUserId = UUID.randomUUID();
        UUID horseId = UUID.randomUUID();

        Trip trip = trip(driverId, coordId, custUserId, TripStatus.IN_TRANSIT);
        trip.setCurrentLat(35.6895);
        trip.setCurrentLng(139.6917);

        Horse horse = new Horse();
        horse.setId(horseId);
        horse.setName("Equinox");
        OrderHorse oh = new OrderHorse();
        oh.setOrder(trip.getOrder());
        oh.setHorse(horse);

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));

        // 1. Auto-detected types rejected -> 400
        assertEquals(ErrorCode.INCIDENT_INVALID,
                assertThrows(AppException.class, () -> service().reportIncident(driverId, Role.DRIVER, trip.getId(),
                        new CreateIncidentRequest(IncidentType.ROUTE_DEVIATION, Severity.HIGH,
                                "Thử báo lệch tuyến thủ công", null, null, null, null)))
                        .getErrorCode());

        // 2. HORSE_MEDICAL without horseId -> 400
        assertEquals(ErrorCode.INCIDENT_INVALID,
                assertThrows(AppException.class, () -> service().reportIncident(driverId, Role.DRIVER, trip.getId(),
                        new CreateIncidentRequest(IncidentType.HORSE_MEDICAL, Severity.CRITICAL,
                                "Ngựa bị sốt cao cần kiểm tra", null, null, null, null)))
                        .getErrorCode());

        // 3. Only latitude without longitude -> 400
        assertEquals(ErrorCode.INCIDENT_INVALID,
                assertThrows(AppException.class, () -> service().reportIncident(driverId, Role.DRIVER, trip.getId(),
                        new CreateIncidentRequest(IncidentType.TRAFFIC_JAM, Severity.MEDIUM,
                                "Kẹt xe kéo dài tại cửa ngõ", null, 35.1, null, null)))
                        .getErrorCode());

        // 4. Valid CRITICAL HORSE_MEDICAL without coords -> falls back to trip's last GPS & alerts Coord + Manager + Customer (not reporter)
        when(orderHorseRepository.findByOrderId(trip.getOrder().getId())).thenReturn(List.of(oh));
        when(userRepository.findIdsByRoleAndStatus(Role.LOGISTICS_MANAGER, UserStatus.ACTIVE)).thenReturn(List.of(managerId));
        when(incidentRepository.save(any())).thenAnswer(inv -> {
            Incident i = inv.getArgument(0);
            i.setId(UUID.randomUUID());
            return i;
        });

        String img = "images/2026/12/" + UUID.randomUUID() + ".jpg";
        IncidentResponse res = service().reportIncident(driverId, Role.DRIVER, trip.getId(),
                new CreateIncidentRequest(IncidentType.HORSE_MEDICAL, Severity.CRITICAL,
                        "Ngựa có biểu hiện mất nước", horseId, null, null, img));

        assertEquals(IncidentStatus.OPEN, res.status());
        assertEquals(35.6895, res.latitude());
        assertEquals(139.6917, res.longitude());
        assertEquals("Equinox", res.horseName());

        ArgumentCaptor<Collection<UUID>> recipients = ArgumentCaptor.forClass(Collection.class);
        verify(notificationService).notifyUsers(recipients.capture(), eq(NotificationType.INCIDENT_ALERT),
                any(), any(), eq(trip.getOrder().getId()), eq(trip.getId()));
        assertTrue(recipients.getValue().containsAll(List.of(coordId, managerId, custUserId)));
        assertFalse(recipients.getValue().contains(driverId));
    }

    @Test
    @SuppressWarnings("unchecked")
    void updateStatusEnforcesTransitionsResolutionNoteAndNotifies() {
        UUID driverId = UUID.randomUUID();
        UUID coordId = UUID.randomUUID();
        UUID custUserId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();

        Trip trip = trip(driverId, coordId, custUserId, TripStatus.IN_TRANSIT);
        User driver = trip.getAssignments().get(0).getUser();
        Incident inc = new Incident();
        inc.setId(UUID.randomUUID());
        inc.setTrip(trip);
        inc.setReportedBy(driver);
        inc.setIncidentType(IncidentType.VEHICLE_BREAKDOWN);
        inc.setSeverity(Severity.HIGH);
        inc.setStatus(IncidentStatus.OPEN);
        inc.setDescription("Xe bị xẹp lốp trên cao tốc");

        User manager = new User();
        manager.setId(managerId);
        manager.setFullName("Manager A");

        when(incidentRepository.findWithDetailsById(inc.getId())).thenReturn(Optional.of(inc));
        when(incidentRepository.lockById(inc.getId())).thenReturn(Optional.of(inc));

        // 1. OPEN -> RESOLVED rejected (must go through HANDLING) -> 409
        assertEquals(ErrorCode.INCIDENT_INVALID_STATUS_TRANSITION,
                assertThrows(AppException.class, () -> service().updateStatus(
                        managerId, Role.LOGISTICS_MANAGER, inc.getId(),
                        new UpdateIncidentStatusRequest(IncidentStatus.RESOLVED, "Đã xong")))
                        .getErrorCode());

        // 2. OPEN -> HANDLING succeeds
        when(incidentRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        IncidentResponse handling = service().updateStatus(managerId, Role.LOGISTICS_MANAGER, inc.getId(),
                new UpdateIncidentStatusRequest(IncidentStatus.HANDLING, null));
        assertEquals(IncidentStatus.HANDLING, handling.status());

        // 3. HANDLING -> RESOLVED without note rejected -> 400
        assertEquals(ErrorCode.INCIDENT_RESOLUTION_REQUIRED,
                assertThrows(AppException.class, () -> service().updateStatus(
                        managerId, Role.LOGISTICS_MANAGER, inc.getId(),
                        new UpdateIncidentStatusRequest(IncidentStatus.RESOLVED, "   ")))
                        .getErrorCode());

        // 4. HANDLING -> RESOLVED with note notifies reporter + customer (HIGH severity)
        when(userRepository.getReferenceById(managerId)).thenReturn(manager);
        IncidentResponse resolved = service().updateStatus(managerId, Role.LOGISTICS_MANAGER, inc.getId(),
                new UpdateIncidentStatusRequest(IncidentStatus.RESOLVED, "Đã thay lốp dự phòng an toàn"));

        assertEquals(IncidentStatus.RESOLVED, resolved.status());
        assertEquals(managerId, resolved.resolvedById());
        assertEquals(NOW, resolved.resolvedAt());

        ArgumentCaptor<Collection<UUID>> recipients = ArgumentCaptor.forClass(Collection.class);
        verify(notificationService, org.mockito.Mockito.times(2)).notifyUsers(recipients.capture(),
                eq(NotificationType.INCIDENT_ALERT), any(), any(), eq(trip.getOrder().getId()), eq(trip.getId()));
        Collection<UUID> closedRecipients = recipients.getAllValues().get(1);
        assertTrue(closedRecipients.containsAll(List.of(driverId, custUserId)));
    }

    private static Trip trip(UUID driverId, UUID coordId, UUID custUserId, TripStatus status) {
        User coord = new User();
        coord.setId(coordId);
        coord.setFullName("Coord A");
        coord.setRole(Role.FLEET_COORDINATOR);

        User custUser = new User();
        custUser.setId(custUserId);
        custUser.setRole(Role.CUSTOMER);
        Customer customer = new Customer();
        customer.setId(UUID.randomUUID());
        customer.setUser(custUser);

        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode("ORD-INC-01");
        order.setCoordinator(coord);
        order.setCustomer(customer);

        Trip trip = new Trip();
        trip.setId(UUID.randomUUID());
        trip.setOrder(order);
        trip.setSequenceNo(1);
        trip.setStatus(status);

        User driver = new User();
        driver.setId(driverId);
        driver.setFullName("Driver A");
        driver.setRole(Role.DRIVER);
        TripAssignment assignment = new TripAssignment();
        assignment.setTrip(trip);
        assignment.setUser(driver);
        assignment.setAssignmentRole(AssignmentRole.DRIVER);
        trip.getAssignments().add(assignment);
        return trip;
    }
}

