package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import umastar.config.CloudinaryProperties;
import umastar.dto.request.CreateHorseConditionRequest;
import umastar.dto.response.HorseConditionResponse;
import umastar.dto.response.PageResponse;
import umastar.entity.Customer;
import umastar.entity.Horse;
import umastar.entity.HorseConditionLog;
import umastar.entity.OrderHorse;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.User;
import umastar.enums.AssignmentRole;
import umastar.enums.HorseCondition;
import umastar.enums.HorseConditionStage;
import umastar.enums.NotificationType;
import umastar.enums.Role;
import umastar.enums.TripStatus;
import umastar.enums.UserStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.HorseConditionMapper;
import umastar.repository.HorseConditionLogRepository;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HorseConditionServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-19T10:00:00Z");

    @Mock
    private TripRepository tripRepository;
    @Mock
    private OrderHorseRepository orderHorseRepository;
    @Mock
    private HorseConditionLogRepository logRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;

    private HorseConditionServiceImpl service() {
        return new HorseConditionServiceImpl(
                tripRepository,
                orderHorseRepository,
                logRepository,
                userRepository,
                new HorseConditionMapper(),
                new StoredImageUrlPolicy("local", new CloudinaryProperties()),
                notificationService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void recordConditionValidatesAssignmentStageHorseNoteAndPhotoUrl() {
        UUID driverId = UUID.randomUUID();
        UUID coordId = UUID.randomUUID();
        UUID custUserId = UUID.randomUUID();
        UUID horseId = UUID.randomUUID();

        Trip trip = trip(driverId, coordId, custUserId, TripStatus.PLANNED);
        Horse horse = horse(horseId, "Special Week", "MC-001");
        OrderHorse orderHorse = new OrderHorse();
        orderHorse.setOrder(trip.getOrder());
        orderHorse.setHorse(horse);

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));

        // 1. Unassigned staff -> 403 TRIP_NOT_ASSIGNED_STAFF
        CreateHorseConditionRequest preStable = new CreateHorseConditionRequest(
                horseId, HorseConditionStage.PRE_DEPARTURE, HorseCondition.STABLE, "   ", List.of("   "));
        assertEquals(ErrorCode.TRIP_NOT_ASSIGNED_STAFF,
                assertThrows(AppException.class, () -> service().recordCondition(UUID.randomUUID(), trip.getId(), preStable))
                        .getErrorCode());

        // 2. PLANNED trip cannot record IN_TRANSIT or ON_ARRIVAL -> 409 HORSE_CONDITION_STAGE_INVALID
        CreateHorseConditionRequest inTransitReq = new CreateHorseConditionRequest(
                horseId, HorseConditionStage.IN_TRANSIT, HorseCondition.STABLE, null, null);
        assertEquals(ErrorCode.HORSE_CONDITION_STAGE_INVALID,
                assertThrows(AppException.class, () -> service().recordCondition(driverId, trip.getId(), inTransitReq))
                        .getErrorCode());

        CreateHorseConditionRequest onArrivalReq = new CreateHorseConditionRequest(
                horseId, HorseConditionStage.ON_ARRIVAL, HorseCondition.STABLE, null, null);
        assertEquals(ErrorCode.HORSE_CONDITION_STAGE_INVALID,
                assertThrows(AppException.class, () -> service().recordCondition(driverId, trip.getId(), onArrivalReq))
                        .getErrorCode());

        // 3. Horse not in order -> 400 TRIP_HORSE_NOT_IN_ORDER
        when(orderHorseRepository.findByOrderId(trip.getOrder().getId())).thenReturn(List.of(orderHorse));
        CreateHorseConditionRequest wrongHorse = new CreateHorseConditionRequest(
                UUID.randomUUID(), HorseConditionStage.PRE_DEPARTURE, HorseCondition.STABLE, null, null);
        assertEquals(ErrorCode.TRIP_HORSE_NOT_IN_ORDER,
                assertThrows(AppException.class, () -> service().recordCondition(driverId, trip.getId(), wrongHorse))
                        .getErrorCode());

        // 4. Abnormal condition without note -> 400 HORSE_CONDITION_INVALID
        for (HorseCondition abnormal : List.of(HorseCondition.NOT_EATING, HorseCondition.STRESSED, HorseCondition.CLIMATE_CHANGE)) {
            CreateHorseConditionRequest missingNote = new CreateHorseConditionRequest(
                    horseId, HorseConditionStage.PRE_DEPARTURE, abnormal, "   ", null);
            assertEquals(ErrorCode.HORSE_CONDITION_INVALID,
                    assertThrows(AppException.class, () -> service().recordCondition(driverId, trip.getId(), missingNote))
                            .getErrorCode());
        }

        // 5. Invalid photo URL -> 400 HORSE_CONDITION_INVALID
        CreateHorseConditionRequest badPhoto = new CreateHorseConditionRequest(
                horseId, HorseConditionStage.PRE_DEPARTURE, HorseCondition.STABLE, null,
                List.of("https://evil.example.com/photo.jpg"));
        assertEquals(ErrorCode.HORSE_CONDITION_INVALID,
                assertThrows(AppException.class, () -> service().recordCondition(driverId, trip.getId(), badPhoto))
                        .getErrorCode());

        // 6. DELIVERED / CANCELLED trip rejects even PRE_DEPARTURE -> 409 HORSE_CONDITION_STAGE_INVALID
        trip.setStatus(TripStatus.DELIVERED);
        assertEquals(ErrorCode.HORSE_CONDITION_STAGE_INVALID,
                assertThrows(AppException.class, () -> service().recordCondition(driverId, trip.getId(), preStable))
                        .getErrorCode());

        verifyNoInteractions(logRepository, notificationService);
    }

    @Test
    void recordConditionStableSavesWithoutAlertAndAbnormalNotifiesCoordinatorAndManagers() {
        UUID driverId = UUID.randomUUID();
        UUID coordId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();
        UUID horseId = UUID.randomUUID();

        Trip trip = trip(driverId, coordId, UUID.randomUUID(), TripStatus.DEPARTED);
        Horse horse = horse(horseId, "Silence Suzuka", "MC-002");
        OrderHorse orderHorse = new OrderHorse();
        orderHorse.setOrder(trip.getOrder());
        orderHorse.setHorse(horse);

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));
        when(orderHorseRepository.findByOrderId(trip.getOrder().getId())).thenReturn(List.of(orderHorse));
        when(logRepository.save(any())).thenAnswer(inv -> {
            HorseConditionLog saved = inv.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        String img1 = "images/2026/12/" + UUID.randomUUID() + ".jpg";
        String img2 = "images/2026/12/" + UUID.randomUUID() + ".png";

        // Stable condition -> saves without notification
        HorseConditionResponse stable = service().recordCondition(driverId, trip.getId(),
                new CreateHorseConditionRequest(horseId, HorseConditionStage.PRE_DEPARTURE,
                        HorseCondition.STABLE, "   ", List.of(img1, " ")));
        assertEquals(HorseCondition.STABLE, stable.condition());
        assertEquals(List.of(img1), stable.photoUrls());
        assertEquals(NOW, stable.recordedAt());
        verifyNoInteractions(notificationService);

        // Abnormal condition in IN_TRANSIT -> notifies coordinator + managers
        trip.setStatus(TripStatus.IN_TRANSIT);
        when(userRepository.findIdsByRoleAndStatus(Role.LOGISTICS_MANAGER, UserStatus.ACTIVE))
                .thenReturn(List.of(managerId));

        HorseConditionResponse abnormal = service().recordCondition(driverId, trip.getId(),
                new CreateHorseConditionRequest(horseId, HorseConditionStage.IN_TRANSIT,
                        HorseCondition.STRESSED, "Ngựa thở gấp", List.of(img2)));

        assertEquals(HorseCondition.STRESSED, abnormal.condition());
        assertEquals("Ngựa thở gấp", abnormal.note());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<UUID>> recipientsCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(notificationService).notifyUsers(
                recipientsCaptor.capture(),
                eq(NotificationType.INCIDENT_ALERT),
                any(),
                any(),
                eq(trip.getOrder().getId()),
                eq(trip.getId()));
        assertTrue(recipientsCaptor.getValue().containsAll(List.of(coordId, managerId)));
    }

    @Test
    @SuppressWarnings("unchecked")
    void listConditionsEnforcesRbacPerRole() {
        UUID driverId = UUID.randomUUID();
        UUID coordId = UUID.randomUUID();
        UUID custUserId = UUID.randomUUID();

        Trip trip = trip(driverId, coordId, custUserId, TripStatus.IN_TRANSIT);
        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));

        // Customer of other order -> 404 TRIP_NOT_FOUND
        assertEquals(ErrorCode.TRIP_NOT_FOUND,
                assertThrows(AppException.class, () -> service().listConditions(
                        UUID.randomUUID(), Role.CUSTOMER, trip.getId(), null, null, null, null, null))
                        .getErrorCode());

        // Coordinator not owning order -> 403 TRIP_NOT_ASSIGNED_COORDINATOR
        assertEquals(ErrorCode.TRIP_NOT_ASSIGNED_COORDINATOR,
                assertThrows(AppException.class, () -> service().listConditions(
                        UUID.randomUUID(), Role.FLEET_COORDINATOR, trip.getId(), null, null, null, null, null))
                        .getErrorCode());

        // Unassigned driver -> 403 TRIP_NOT_ASSIGNED_STAFF
        assertEquals(ErrorCode.TRIP_NOT_ASSIGNED_STAFF,
                assertThrows(AppException.class, () -> service().listConditions(
                        UUID.randomUUID(), Role.DRIVER, trip.getId(), null, null, null, null, null))
                        .getErrorCode());

        // Owner customer succeeds
        Horse horse = horse(UUID.randomUUID(), "Tokai Teio", "MC-003");
        HorseConditionLog log = new HorseConditionLog();
        log.setId(UUID.randomUUID());
        log.setTrip(trip);
        log.setHorse(horse);
        log.setRecordedBy(trip.getAssignments().get(0).getUser());
        log.setStage(HorseConditionStage.IN_TRANSIT);
        log.setCondition(HorseCondition.CLIMATE_CHANGE);
        log.setNote("Nhiệt độ giảm nhẹ");
        log.setRecordedAt(NOW);
        when(logRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(log)));

        PageResponse<HorseConditionResponse> res = service().listConditions(
                custUserId, Role.CUSTOMER, trip.getId(), null, null, 0, 10, null);
        assertEquals(1, res.content().size());
        assertEquals("Tokai Teio", res.content().get(0).horseName());
    }

    private static Trip trip(UUID driverId, UUID coordId, UUID custUserId, TripStatus status) {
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
        order.setOrderCode("ORD-TEST-01");
        order.setCoordinator(coord);
        order.setCustomer(customer);

        Trip trip = new Trip();
        trip.setId(UUID.randomUUID());
        trip.setOrder(order);
        trip.setSequenceNo(1);
        trip.setStatus(status);

        User driver = new User();
        driver.setId(driverId);
        driver.setFullName("Tài xế A");
        driver.setRole(Role.DRIVER);

        TripAssignment assignment = new TripAssignment();
        assignment.setTrip(trip);
        assignment.setUser(driver);
        assignment.setAssignmentRole(AssignmentRole.DRIVER);
        trip.getAssignments().add(assignment);
        return trip;
    }

    private static Horse horse(UUID id, String name, String microchip) {
        Horse h = new Horse();
        h.setId(id);
        h.setName(name);
        h.setMicrochipNo(microchip);
        return h;
    }
}

