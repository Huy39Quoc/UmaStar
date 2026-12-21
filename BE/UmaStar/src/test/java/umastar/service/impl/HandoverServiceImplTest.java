package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.config.CloudinaryProperties;
import umastar.dto.request.ConfirmHandoverRequest;
import umastar.dto.request.CreateHandoverRequest;
import umastar.dto.response.HandoverResponse;
import umastar.entity.Customer;
import umastar.entity.Handover;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.TripStop;
import umastar.entity.User;
import umastar.entity.Vehicle;
import umastar.enums.AssignmentRole;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.StopStatus;
import umastar.enums.StopType;
import umastar.enums.TripStatus;
import umastar.enums.VehicleStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.HandoverMapper;
import umastar.repository.HandoverRepository;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HandoverServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-19T14:30:00Z");

    @Mock
    private TripRepository tripRepository;
    @Mock
    private HandoverRepository handoverRepository;
    @Mock
    private TripStatusLogRepository statusLogRepository;
    @Mock
    private NotificationService notificationService;

    private HandoverServiceImpl service() {
        return new HandoverServiceImpl(
                tripRepository,
                handoverRepository,
                statusLogRepository,
                new HandoverMapper(),
                new StoredImageUrlPolicy("local", new CloudinaryProperties()),
                notificationService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void createHandoverValidatesSignatureDestinationAndTransitionsMultiLegOrderOnlyWhenAllDelivered() {
        UUID driverId = UUID.randomUUID();
        UUID coordId = UUID.randomUUID();
        UUID custUserId = UUID.randomUUID();
        Trip trip = trip(driverId, coordId, custUserId, TripStatus.IN_TRANSIT, StopStatus.PENDING);

        String sigUrl = "signatures/2026/12/" + UUID.randomUUID() + ".png";
        String photoUrl = "images/2026/12/" + UUID.randomUUID() + ".jpg";

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));

        // 1. Destination not ARRIVED -> 409 HANDOVER_DESTINATION_NOT_ARRIVED
        CreateHandoverRequest validReq = new CreateHandoverRequest(
                "Nguyễn Văn Nhận", "0901234567", null, "Ngựa khỏe", sigUrl, photoUrl);
        assertEquals(ErrorCode.HANDOVER_DESTINATION_NOT_ARRIVED,
                assertThrows(AppException.class, () -> service().createHandover(driverId, trip.getId(), validReq))
                        .getErrorCode());

        // 2. Signature URL cannot use IMAGE path -> 400 HANDOVER_INVALID
        trip.getStops().get(1).setStatus(StopStatus.ARRIVED);
        CreateHandoverRequest wrongSigReq = new CreateHandoverRequest(
                "Nguyễn Văn Nhận", "0901234567", null, "Ngựa khỏe", photoUrl, photoUrl);
        assertEquals(ErrorCode.HANDOVER_INVALID,
                assertThrows(AppException.class, () -> service().createHandover(driverId, trip.getId(), wrongSigReq))
                        .getErrorCode());

        // 3. Multi-leg order where leg 2 is still PLANNED -> leg 1 becomes DELIVERED, vehicle becomes AVAILABLE, order stays IN_TRANSIT
        Trip leg2 = new Trip();
        leg2.setId(UUID.randomUUID());
        leg2.setStatus(TripStatus.PLANNED);
        when(tripRepository.saveAndFlush(trip)).thenReturn(trip);
        when(handoverRepository.save(any())).thenAnswer(inv -> {
            Handover h = inv.getArgument(0);
            h.setId(UUID.randomUUID());
            return h;
        });
        when(tripRepository.findByOrderIdOrderBySequenceNoAsc(trip.getOrder().getId()))
                .thenReturn(List.of(trip, leg2));

        HandoverResponse partial = service().createHandover(driverId, trip.getId(), validReq);
        assertEquals(TripStatus.DELIVERED, trip.getStatus());
        assertEquals(NOW, trip.getActualEnd());
        assertEquals(VehicleStatus.AVAILABLE, trip.getVehicle().getStatus());
        assertEquals(OrderStatus.IN_TRANSIT, trip.getOrder().getStatus());
        assertEquals("Trường Đua Đích", partial.handoverLocation());
        verify(notificationService).notifyUsers(eq(List.of(coordId)), eq(NotificationType.STATUS_UPDATE),
                any(), any(), eq(trip.getOrder().getId()), eq(trip.getId()));
    }

    @Test
    void confirmHandoverTransitionsOrderToCompletedOnlyWhenDeliveredAndAllConfirmed() {
        UUID custUserId = UUID.randomUUID();
        UUID coordId = UUID.randomUUID();
        Trip trip = trip(UUID.randomUUID(), coordId, custUserId, TripStatus.DELIVERED, StopStatus.ARRIVED);
        trip.getOrder().setStatus(OrderStatus.DELIVERED);

        Handover handover = new Handover();
        handover.setId(UUID.randomUUID());
        handover.setTrip(trip);
        handover.setOrder(trip.getOrder());
        handover.setConfirmedByCustomer(false);

        when(handoverRepository.lockById(handover.getId())).thenReturn(Optional.of(handover));

        // 1. Non-owner customer -> 404 HANDOVER_NOT_FOUND
        assertEquals(ErrorCode.HANDOVER_NOT_FOUND,
                assertThrows(AppException.class, () -> service().confirmHandover(UUID.randomUUID(), handover.getId(), null))
                        .getErrorCode());

        // 2. Owner confirms -> COMPLETED when no unconfirmed handovers remain
        when(handoverRepository.saveAndFlush(handover)).thenReturn(handover);
        when(handoverRepository.existsByOrderIdAndConfirmedByCustomerFalse(trip.getOrder().getId())).thenReturn(false);

        HandoverResponse confirmed = service().confirmHandover(custUserId, handover.getId(),
                new ConfirmHandoverRequest(5, "Rất hài lòng"));
        assertTrue(confirmed.confirmedByCustomer());
        assertEquals(NOW, confirmed.confirmedAt());
        assertEquals(Short.valueOf((short) 5), confirmed.rating());
        assertEquals(OrderStatus.COMPLETED, trip.getOrder().getStatus());

        // 3. Re-confirm -> 409 HANDOVER_ALREADY_CONFIRMED
        assertFalse(handoverRepository.existsByOrderIdAndConfirmedByCustomerFalse(trip.getOrder().getId()));
        assertEquals(ErrorCode.HANDOVER_ALREADY_CONFIRMED,
                assertThrows(AppException.class, () -> service().confirmHandover(custUserId, handover.getId(), null))
                        .getErrorCode());
    }

    private static Trip trip(UUID driverId, UUID coordId, UUID custUserId, TripStatus status, StopStatus destStatus) {
        User coord = new User();
        coord.setId(coordId);

        User custUser = new User();
        custUser.setId(custUserId);
        Customer customer = new Customer();
        customer.setId(UUID.randomUUID());
        customer.setUser(custUser);

        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode("ORD-HO-01");
        order.setStatus(OrderStatus.IN_TRANSIT);
        order.setCoordinator(coord);
        order.setCustomer(customer);

        Vehicle vehicle = new Vehicle();
        vehicle.setId(UUID.randomUUID());
        vehicle.setStatus(VehicleStatus.IN_USE);

        Trip trip = new Trip();
        trip.setId(UUID.randomUUID());
        trip.setOrder(order);
        trip.setVehicle(vehicle);
        trip.setSequenceNo(1);
        trip.setStatus(status);

        TripStop origin = new TripStop();
        origin.setSequenceNo(1);
        origin.setStopType(StopType.ORIGIN);
        origin.setLocationName("Chuồng Xuất Phát");
        TripStop dest = new TripStop();
        dest.setSequenceNo(2);
        dest.setStopType(StopType.DESTINATION);
        dest.setLocationName("Trường Đua Đích");
        dest.setStatus(destStatus);
        dest.setLatitude(35.6);
        dest.setLongitude(139.7);
        trip.getStops().add(origin);
        trip.getStops().add(dest);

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

