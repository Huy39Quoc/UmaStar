package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.dto.request.CreateTripAssignmentRequest;
import umastar.dto.response.TripAssignmentResponse;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.User;
import umastar.enums.AssignmentRole;
import umastar.enums.NotificationType;
import umastar.enums.Role;
import umastar.enums.TripStatus;
import umastar.enums.UserStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.TripAssignmentMapper;
import umastar.repository.TripAssignmentRepository;
import umastar.repository.TripRepository;
import umastar.repository.UserRepository;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TripAssignmentServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-16T08:00:00Z");
    private static final Instant START = Instant.parse("2026-12-20T08:00:00Z");
    private static final Instant END = Instant.parse("2026-12-20T20:00:00Z");

    @Mock
    private TripRepository tripRepository;
    @Mock
    private TripAssignmentRepository assignmentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;

    private TripAssignmentServiceImpl service() {
        return new TripAssignmentServiceImpl(tripRepository, assignmentRepository, userRepository,
                new TripAssignmentMapper(), notificationService, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void addAssignmentValidatesPermissionsStatusRoleDuplicatesOverlapAndSorts() {
        UUID coordId = UUID.randomUUID();
        User coord = user(coordId, "Điều Phối A", Role.FLEET_COORDINATOR, UserStatus.ACTIVE);
        Trip trip = trip(coord, TripStatus.PLANNED);
        trip.setConfirmed(true);
        trip.setConfirmedAt(NOW.minusSeconds(60));

        User inactiveDriver = user(UUID.randomUUID(), "Tài Xế Khóa", Role.DRIVER, UserStatus.INACTIVE);
        User wrongRoleDriver = user(UUID.randomUUID(), "Escort Role", Role.ESCORT, UserStatus.ACTIVE);
        User driver = user(UUID.randomUUID(), "Tài Xế 1", Role.DRIVER, UserStatus.ACTIVE);
        User escort = user(UUID.randomUUID(), "Escort 1", Role.ESCORT, UserStatus.ACTIVE);

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));

        // Wrong coordinator -> 403 TRIP_NOT_ASSIGNED_COORDINATOR
        assertEquals(ErrorCode.TRIP_NOT_ASSIGNED_COORDINATOR,
                assertThrows(AppException.class, () -> service().addAssignment(
                        UUID.randomUUID(), trip.getId(),
                        new CreateTripAssignmentRequest(driver.getId(), AssignmentRole.DRIVER))).getErrorCode());

        // User not found -> 404 USER_NOT_FOUND
        UUID missingUserId = UUID.randomUUID();
        when(userRepository.findById(missingUserId)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.USER_NOT_FOUND,
                assertThrows(AppException.class, () -> service().addAssignment(
                        coordId, trip.getId(),
                        new CreateTripAssignmentRequest(missingUserId, AssignmentRole.DRIVER))).getErrorCode());

        // Inactive user / mismatched role -> 400 TRIP_ASSIGNEE_INVALID
        when(userRepository.findById(inactiveDriver.getId())).thenReturn(Optional.of(inactiveDriver));
        assertEquals(ErrorCode.TRIP_ASSIGNEE_INVALID,
                assertThrows(AppException.class, () -> service().addAssignment(
                        coordId, trip.getId(),
                        new CreateTripAssignmentRequest(inactiveDriver.getId(), AssignmentRole.DRIVER))).getErrorCode());

        when(userRepository.findById(wrongRoleDriver.getId())).thenReturn(Optional.of(wrongRoleDriver));
        assertEquals(ErrorCode.TRIP_ASSIGNEE_INVALID,
                assertThrows(AppException.class, () -> service().addAssignment(
                        coordId, trip.getId(),
                        new CreateTripAssignmentRequest(wrongRoleDriver.getId(), AssignmentRole.DRIVER))).getErrorCode());

        // Overlapping schedule -> 409 TRIP_ASSIGNEE_SCHEDULE_CONFLICT
        when(userRepository.findById(driver.getId())).thenReturn(Optional.of(driver));
        when(assignmentRepository.existsUserAssignmentOverlapping(
                driver.getId(), trip.getId(), TripServiceImpl.ACTIVE_TRIP_STATUSES, START, END)).thenReturn(true);
        assertEquals(ErrorCode.TRIP_ASSIGNEE_SCHEDULE_CONFLICT,
                assertThrows(AppException.class, () -> service().addAssignment(
                        coordId, trip.getId(),
                        new CreateTripAssignmentRequest(driver.getId(), AssignmentRole.DRIVER))).getErrorCode());

        // Add ESCORT first, then DRIVER -> clears confirmation and returns DRIVER before ESCORT
        when(userRepository.findById(escort.getId())).thenReturn(Optional.of(escort));
        when(assignmentRepository.existsUserAssignmentOverlapping(
                escort.getId(), trip.getId(), TripServiceImpl.ACTIVE_TRIP_STATUSES, START, END)).thenReturn(false);
        when(tripRepository.saveAndFlush(trip)).thenAnswer(inv -> {
            for (TripAssignment a : trip.getAssignments()) {
                if (a.getId() == null) {
                    a.setId(UUID.randomUUID());
                }
            }
            return trip;
        });

        List<TripAssignmentResponse> afterEscort = service().addAssignment(coordId, trip.getId(),
                new CreateTripAssignmentRequest(escort.getId(), AssignmentRole.ESCORT));
        assertEquals(1, afterEscort.size());
        assertEquals(AssignmentRole.ESCORT, afterEscort.get(0).assignmentRole());
        assertFalse(trip.isConfirmed());
        assertNull(trip.getConfirmedAt());

        when(assignmentRepository.existsUserAssignmentOverlapping(
                driver.getId(), trip.getId(), TripServiceImpl.ACTIVE_TRIP_STATUSES, START, END)).thenReturn(false);
        List<TripAssignmentResponse> afterDriver = service().addAssignment(coordId, trip.getId(),
                new CreateTripAssignmentRequest(driver.getId(), AssignmentRole.DRIVER));
        assertEquals(List.of(AssignmentRole.DRIVER, AssignmentRole.ESCORT),
                afterDriver.stream().map(TripAssignmentResponse::assignmentRole).toList());
        assertEquals("Điều Phối A", afterDriver.get(0).assignedByName());

        // Duplicate (driver, DRIVER) -> 409 TRIP_ASSIGNEE_ALREADY_ASSIGNED
        assertEquals(ErrorCode.TRIP_ASSIGNEE_ALREADY_ASSIGNED,
                assertThrows(AppException.class, () -> service().addAssignment(
                        coordId, trip.getId(),
                        new CreateTripAssignmentRequest(driver.getId(), AssignmentRole.DRIVER))).getErrorCode());

        // Non-PLANNED trip -> 409 TRIP_NOT_EDITABLE
        trip.setStatus(TripStatus.DEPARTED);
        assertEquals(ErrorCode.TRIP_NOT_EDITABLE,
                assertThrows(AppException.class, () -> service().addAssignment(
                        coordId, trip.getId(),
                        new CreateTripAssignmentRequest(driver.getId(), AssignmentRole.DRIVER))).getErrorCode());
    }

    @Test
    void deleteAssignmentClearsConfirmationAndNotifiesOnlyWhenPreviouslyConfirmed() {
        UUID coordId = UUID.randomUUID();
        User coord = user(coordId, "Điều Phối A", Role.FLEET_COORDINATOR, UserStatus.ACTIVE);
        Trip trip = trip(coord, TripStatus.PLANNED);
        User driver = user(UUID.randomUUID(), "Tài Xế 1", Role.DRIVER, UserStatus.ACTIVE);
        User escort = user(UUID.randomUUID(), "Escort 1", Role.ESCORT, UserStatus.ACTIVE);

        TripAssignment a1 = assignment(UUID.randomUUID(), trip, driver, AssignmentRole.DRIVER, coord);
        TripAssignment a2 = assignment(UUID.randomUUID(), trip, escort, AssignmentRole.ESCORT, coord);
        trip.getAssignments().addAll(List.of(a1, a2));

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));
        when(tripRepository.saveAndFlush(trip)).thenReturn(trip);

        // Missing assignment -> 404 TRIP_ASSIGNMENT_NOT_FOUND
        assertEquals(ErrorCode.TRIP_ASSIGNMENT_NOT_FOUND,
                assertThrows(AppException.class, () -> service().deleteAssignment(coordId, trip.getId(), UUID.randomUUID()))
                        .getErrorCode());

        // Unconfirmed trip -> removes silently without notification
        List<TripAssignmentResponse> remaining1 = service().deleteAssignment(coordId, trip.getId(), a2.getId());
        assertEquals(1, remaining1.size());
        verifyNoInteractions(notificationService);

        // Confirmed trip -> clears confirmation and notifies removed user
        trip.setConfirmed(true);
        trip.setConfirmedAt(NOW.minus(1, ChronoUnit.HOURS));
        List<TripAssignmentResponse> remaining2 = service().deleteAssignment(coordId, trip.getId(), a1.getId());
        assertEquals(0, remaining2.size());
        assertFalse(trip.isConfirmed());
        assertNull(trip.getConfirmedAt());
        verify(notificationService).notify(eq(driver.getId()), eq(NotificationType.ORDER_UPDATE),
                anyString(), anyString(), eq(trip.getOrder().getId()), eq(trip.getId()));
    }

    private static User user(UUID id, String fullName, Role role, UserStatus status) {
        User u = new User();
        u.setId(id);
        u.setFullName(fullName);
        u.setPhone("0901234567");
        u.setRole(role);
        u.setStatus(status);
        return u;
    }

    private static Trip trip(User coord, TripStatus status) {
        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode("ORD-ASN-1");
        order.setCoordinator(coord);

        Trip trip = new Trip();
        trip.setId(UUID.randomUUID());
        trip.setOrder(order);
        trip.setSequenceNo(1);
        trip.setStatus(status);
        trip.setPlannedStart(START);
        trip.setPlannedEnd(END);
        return trip;
    }

    private static TripAssignment assignment(UUID id, Trip trip, User assignee, AssignmentRole role, User assignedBy) {
        TripAssignment a = new TripAssignment();
        a.setId(id);
        a.setTrip(trip);
        a.setUser(assignee);
        a.setAssignmentRole(role);
        a.setAssignedBy(assignedBy);
        a.setAssignedAt(NOW.minusSeconds(30));
        return a;
    }
}

