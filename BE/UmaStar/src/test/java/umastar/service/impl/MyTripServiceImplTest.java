package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import umastar.dto.response.MyTripDetailResponse;
import umastar.dto.response.MyTripSummaryResponse;
import umastar.dto.response.PageResponse;
import umastar.entity.Horse;
import umastar.entity.OrderHorse;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.TripStop;
import umastar.entity.User;
import umastar.entity.Vehicle;
import umastar.enums.AssignmentRole;
import umastar.enums.HorseSex;
import umastar.enums.StopType;
import umastar.enums.TransportType;
import umastar.enums.TripStatus;
import umastar.enums.VehicleStatus;
import umastar.enums.VehicleType;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.MyTripMapper;
import umastar.mapper.TripMapper;
import umastar.mapper.TripStopMapper;
import umastar.repository.OrderHorseRepository;
import umastar.repository.TripAssignmentRepository;
import umastar.repository.TripRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MyTripServiceImplTest {

    private static final Instant START = Instant.parse("2026-12-20T08:00:00Z");

    @Mock
    private TripRepository tripRepository;
    @Mock
    private TripAssignmentRepository assignmentRepository;
    @Mock
    private OrderHorseRepository orderHorseRepository;

    private MyTripServiceImpl service() {
        return new MyTripServiceImpl(tripRepository, assignmentRepository, orderHorseRepository,
                new MyTripMapper(new TripMapper(), new TripStopMapper()));
    }

    @Test
    void getMyTripsBatchLoadsRolesAndHorseCountsAndSkipsEmptyExtraQueries() {
        UUID userId = UUID.randomUUID();

        // Empty page -> does not query assignments or order horses
        when(tripRepository.findAssignedToUser(eq(userId), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        PageResponse<MyTripSummaryResponse> empty = service().getMyTrips(userId, null, 0, 10);
        assertTrue(empty.content().isEmpty());
        verifyNoInteractions(assignmentRepository, orderHorseRepository);

        // Filtered by status -> batch loads role & horseCount
        Trip t1 = trip(UUID.randomUUID(), "ORD-MY-1", TripStatus.PLANNED);
        TripAssignment a1 = assignment(UUID.randomUUID(), t1, user(userId, "Tài Xế"), AssignmentRole.DRIVER);
        when(tripRepository.findAssignedToUserAndStatus(eq(userId), eq(TripStatus.PLANNED), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(t1)));
        when(assignmentRepository.findByUserIdAndTripIdIn(userId, List.of(t1.getId())))
                .thenReturn(List.of(a1));
        when(orderHorseRepository.countHorsesByOrderIds(List.of(t1.getOrder().getId())))
                .thenReturn(List.of(countProjection(t1.getOrder().getId(), 3L)));

        PageResponse<MyTripSummaryResponse> page = service().getMyTrips(userId, TripStatus.PLANNED, 0, 10);
        assertEquals(1, page.content().size());
        MyTripSummaryResponse item = page.content().get(0);
        assertEquals(AssignmentRole.DRIVER, item.myRole());
        assertEquals(3L, item.horseCount());
        assertEquals("51C-12345", item.vehicle().codeOrPlate());
    }

    @Test
    void getMyTripReturnsOrderedStopsHorsesTeammatesAndHidesUnassignedTrips() {
        UUID userId = UUID.randomUUID();
        UUID teammateDriverId = UUID.randomUUID();
        UUID teammateEscortId = UUID.randomUUID();

        Trip trip = trip(UUID.randomUUID(), "ORD-MY-2", TripStatus.PLANNED);
        trip.setConfirmed(true);
        trip.setConfirmedAt(START.minusSeconds(3600));

        TripStop stop1 = new TripStop();
        stop1.setId(UUID.randomUUID());
        stop1.setSequenceNo(1);
        stop1.setStopType(StopType.ORIGIN);
        stop1.setLocationName("Chuồng Xuất Phát");
        stop1.setPlannedArrival(START);
        TripStop stop2 = new TripStop();
        stop2.setId(UUID.randomUUID());
        stop2.setSequenceNo(2);
        stop2.setStopType(StopType.DESTINATION);
        stop2.setLocationName("Trường Đua");
        stop2.setPlannedArrival(START.plusSeconds(7200));
        trip.getStops().addAll(List.of(stop1, stop2));

        TripAssignment mine = assignment(UUID.randomUUID(), trip, user(userId, "Escort Chính"), AssignmentRole.ESCORT);
        TripAssignment td = assignment(UUID.randomUUID(), trip, user(teammateDriverId, "Tài Xế A"), AssignmentRole.DRIVER);
        TripAssignment te = assignment(UUID.randomUUID(), trip, user(teammateEscortId, "Escort Phụ"), AssignmentRole.ESCORT);
        trip.getAssignments().addAll(List.of(mine, td, te));

        Horse h1 = horse("Special Week", "MC-001", "Nhạy tiếng ồn");
        Horse h2 = horse("Silence Suzuka", "MC-002", "Ăn cỏ khô riêng");
        OrderHorse oh1 = orderHorse(trip.getOrder(), h1, "S2", "Không bật đèn flash", "Khỏe mạnh");
        OrderHorse oh2 = orderHorse(trip.getOrder(), h2, "S1", "Kiểm tra nước mỗi 2h", "Ổn định");

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));
        when(orderHorseRepository.findByOrderId(trip.getOrder().getId())).thenReturn(List.of(oh1, oh2));

        // Unassigned user -> 404 TRIP_NOT_FOUND
        assertEquals(ErrorCode.TRIP_NOT_FOUND,
                assertThrows(AppException.class, () -> service().getMyTrip(UUID.randomUUID(), trip.getId()))
                        .getErrorCode());

        MyTripDetailResponse detail = service().getMyTrip(userId, trip.getId());
        assertEquals(AssignmentRole.ESCORT, detail.myRole());
        assertEquals(2, detail.stops().size());
        assertEquals(List.of("S1", "S2"), detail.horses().stream().map(h -> h.stallNumber()).toList());
        assertEquals("Kiểm tra nước mỗi 2h", detail.horses().get(0).specialNote());
        assertEquals("Ổn định", detail.horses().get(0).preTransportNote());
        assertEquals("Ăn cỏ khô riêng", detail.horses().get(0).healthNotes());
        // Excludes self; sorted DRIVER first then ESCORT
        assertEquals(List.of(teammateDriverId, teammateEscortId),
                detail.teammates().stream().map(t -> t.userId()).toList());
    }

    private static OrderHorseRepository.OrderHorseCount countProjection(UUID orderId, long count) {
        return new OrderHorseRepository.OrderHorseCount() {
            @Override
            public UUID getOrderId() {
                return orderId;
            }

            @Override
            public long getHorseCount() {
                return count;
            }
        };
    }

    private static Trip trip(UUID id, String orderCode, TripStatus status) {
        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode(orderCode);
        order.setTransportType(TransportType.DOMESTIC);

        Vehicle vehicle = new Vehicle();
        vehicle.setId(UUID.randomUUID());
        vehicle.setVehicleType(VehicleType.HORSE_TRUCK);
        vehicle.setCodeOrPlate("51C-12345");
        vehicle.setCapacityHorses(4);
        vehicle.setStatus(VehicleStatus.AVAILABLE);

        Trip trip = new Trip();
        trip.setId(id);
        trip.setOrder(order);
        trip.setVehicle(vehicle);
        trip.setSequenceNo(1);
        trip.setStatus(status);
        trip.setPlannedStart(START);
        trip.setPlannedEnd(START.plusSeconds(7200));
        return trip;
    }

    private static User user(UUID id, String name) {
        User u = new User();
        u.setId(id);
        u.setFullName(name);
        u.setPhone("0901234567");
        return u;
    }

    private static TripAssignment assignment(UUID id, Trip trip, User user, AssignmentRole role) {
        TripAssignment a = new TripAssignment();
        a.setId(id);
        a.setTrip(trip);
        a.setUser(user);
        a.setAssignmentRole(role);
        return a;
    }

    private static Horse horse(String name, String microchip, String healthNotes) {
        Horse h = new Horse();
        h.setId(UUID.randomUUID());
        h.setName(name);
        h.setMicrochipNo(microchip);
        h.setBreed("Thoroughbred");
        h.setSex(HorseSex.STALLION);
        h.setColor("Bay");
        h.setHealthNotes(healthNotes);
        return h;
    }

    private static OrderHorse orderHorse(TransportOrder order, Horse horse, String stall, String specialNote, String preNote) {
        OrderHorse oh = new OrderHorse();
        oh.setId(UUID.randomUUID());
        oh.setOrder(order);
        oh.setHorse(horse);
        oh.setStallNumber(stall);
        oh.setSpecialNote(specialNote);
        oh.setPreTransportNote(preNote);
        return oh;
    }
}

