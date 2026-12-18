package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.dto.request.AdjustStopStatusRequest;
import umastar.dto.response.TripStatusLogResponse;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripStatusLog;
import umastar.entity.TripStop;
import umastar.entity.User;
import umastar.enums.StopStatus;
import umastar.enums.StopType;
import umastar.enums.TripLogStatus;
import umastar.enums.TripStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.TripStatusLogMapper;
import umastar.repository.TripRepository;
import umastar.repository.TripStatusLogRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TripStopStatusServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-18T12:00:00Z");
    private static final Instant START = Instant.parse("2026-12-18T08:00:00Z");

    @Mock
    private TripRepository tripRepository;
    @Mock
    private TripStatusLogRepository statusLogRepository;

    private TripStopStatusServiceImpl service() {
        return new TripStopStatusServiceImpl(tripRepository, statusLogRepository,
                new TripStatusLogMapper(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void adjustStopStatusEnforcesAuthTransitionsRouteOrderAndTimestamps() {
        UUID coordId = UUID.randomUUID();
        Trip trip = trip(coordId, TripStatus.PLANNED);
        TripStop origin = stop(trip, 1, StopType.ORIGIN, "Origin", StopStatus.ARRIVED, START);
        TripStop rest = stop(trip, 2, StopType.REST, "Trạm nghỉ", StopStatus.PENDING, null);
        TripStop customs = stop(trip, 3, StopType.CUSTOMS, "Hải quan", StopStatus.PENDING, null);
        TripStop dest = stop(trip, 4, StopType.DESTINATION, "Trường đua", StopStatus.PENDING, null);
        trip.getStops().addAll(List.of(origin, rest, customs, dest));

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));

        // 1. Unassigned coordinator -> 403 TRIP_NOT_ASSIGNED_COORDINATOR
        assertEquals(ErrorCode.TRIP_NOT_ASSIGNED_COORDINATOR,
                assertThrows(AppException.class, () -> service().adjustStopStatus(UUID.randomUUID(), trip.getId(), rest.getId(),
                        new AdjustStopStatusRequest(StopStatus.SKIPPED, "Bỏ qua", null))).getErrorCode());

        // 2. Not DEPARTED/IN_TRANSIT -> 409 TRIP_NOT_IN_PROGRESS
        assertEquals(ErrorCode.TRIP_NOT_IN_PROGRESS,
                assertThrows(AppException.class, () -> service().adjustStopStatus(coordId, trip.getId(), rest.getId(),
                        new AdjustStopStatusRequest(StopStatus.SKIPPED, "Bỏ qua", null))).getErrorCode());

        trip.setStatus(TripStatus.DEPARTED);

        // 3. ORIGIN cannot be adjusted manually -> 400 TRIP_STOP_INVALID
        assertEquals(ErrorCode.TRIP_STOP_INVALID,
                assertThrows(AppException.class, () -> service().adjustStopStatus(coordId, trip.getId(), origin.getId(),
                        new AdjustStopStatusRequest(StopStatus.PENDING, "Sai", null))).getErrorCode());

        // 4. CLEARED on non-CUSTOMS stop -> 400 TRIP_STOP_INVALID
        rest.setStatus(StopStatus.ARRIVED);
        assertEquals(ErrorCode.TRIP_STOP_INVALID,
                assertThrows(AppException.class, () -> service().adjustStopStatus(coordId, trip.getId(), rest.getId(),
                        new AdjustStopStatusRequest(StopStatus.CLEARED, "Không phải hải quan", null))).getErrorCode());
        rest.setStatus(StopStatus.PENDING);

        // 5. Same state -> 409 TRIP_STATUS_LOG_DUPLICATE; invalid transition PENDING -> CLEARED -> 409 TRIP_STOP_INVALID_TRANSITION
        assertEquals(ErrorCode.TRIP_STATUS_LOG_DUPLICATE,
                assertThrows(AppException.class, () -> service().adjustStopStatus(coordId, trip.getId(), rest.getId(),
                        new AdjustStopStatusRequest(StopStatus.PENDING, "Trùng", null))).getErrorCode());
        assertEquals(ErrorCode.TRIP_STOP_INVALID_TRANSITION,
                assertThrows(AppException.class, () -> service().adjustStopStatus(coordId, trip.getId(), customs.getId(),
                        new AdjustStopStatusRequest(StopStatus.CLEARED, "Chưa đến", null))).getErrorCode());

        // 6. Out of order: CUSTOMS -> ARRIVED while REST is PENDING -> 409 TRIP_STOP_OUT_OF_ORDER
        assertEquals(ErrorCode.TRIP_STOP_OUT_OF_ORDER,
                assertThrows(AppException.class, () -> service().adjustStopStatus(coordId, trip.getId(), customs.getId(),
                        new AdjustStopStatusRequest(StopStatus.ARRIVED, "Nhảy cóc", null))).getErrorCode());

        // 7. Future (>5m) or before actualStart -> 400 TRIP_STATUS_LOG_INVALID
        assertEquals(ErrorCode.TRIP_STATUS_LOG_INVALID,
                assertThrows(AppException.class, () -> service().adjustStopStatus(coordId, trip.getId(), rest.getId(),
                        new AdjustStopStatusRequest(StopStatus.ARRIVED, "Tương lai", NOW.plusSeconds(360)))).getErrorCode());
        assertEquals(ErrorCode.TRIP_STATUS_LOG_INVALID,
                assertThrows(AppException.class, () -> service().adjustStopStatus(coordId, trip.getId(), rest.getId(),
                        new AdjustStopStatusRequest(StopStatus.ARRIVED, "Trước khi chạy", START.minusSeconds(60)))).getErrorCode());

        // 8. Happy path: skip REST -> STOP_SKIPPED, trip stays DEPARTED
        when(tripRepository.saveAndFlush(trip)).thenReturn(trip);
        when(statusLogRepository.save(any(TripStatusLog.class))).thenAnswer(inv -> {
            TripStatusLog l = inv.getArgument(0);
            l.setId(UUID.randomUUID());
            return l;
        });

        TripStatusLogResponse skipped = service().adjustStopStatus(coordId, trip.getId(), rest.getId(),
                new AdjustStopStatusRequest(StopStatus.SKIPPED, "Đi thẳng không nghỉ", null));
        assertTrue(skipped.manual());
        assertEquals(TripLogStatus.STOP_SKIPPED, skipped.status());
        assertEquals(StopStatus.SKIPPED, skipped.stopStatus());
        assertEquals(TripStatus.DEPARTED, skipped.tripStatus());

        // 9. Now CUSTOMS can ARRIVE (even though REST is SKIPPED) -> DEPARTED transitions to IN_TRANSIT
        Instant customsArrivedAt = NOW.minusSeconds(3600);
        TripStatusLogResponse arrived = service().adjustStopStatus(coordId, trip.getId(), customs.getId(),
                new AdjustStopStatusRequest(StopStatus.ARRIVED, "Tài xế quên bấm đến", customsArrivedAt));
        assertEquals(TripLogStatus.ARRIVED_STOP, arrived.status());
        assertEquals(StopStatus.ARRIVED, arrived.stopStatus());
        assertEquals(TripStatus.IN_TRANSIT, arrived.tripStatus());
        assertEquals(customsArrivedAt, customs.getActualArrival());

        // 10. Clear CUSTOMS -> revert CLEARED -> ARRIVED keeps original arrival time
        TripStatusLogResponse cleared = service().adjustStopStatus(coordId, trip.getId(), customs.getId(),
                new AdjustStopStatusRequest(StopStatus.CLEARED, "Đã xong thủ tục", NOW));
        assertEquals(TripLogStatus.CUSTOMS_CLEARED, cleared.status());
        assertEquals(StopStatus.CLEARED, cleared.stopStatus());

        TripStatusLogResponse revertedToArrived = service().adjustStopStatus(coordId, trip.getId(), customs.getId(),
                new AdjustStopStatusRequest(StopStatus.ARRIVED, "Cần kiểm tra bổ sung", NOW));
        assertEquals(StopStatus.ARRIVED, revertedToArrived.stopStatus());
        assertEquals(customsArrivedAt, customs.getActualArrival());

        // 11. Reverting REST while CUSTOMS is non-PENDING fails -> 409 TRIP_STOP_OUT_OF_ORDER
        assertEquals(ErrorCode.TRIP_STOP_OUT_OF_ORDER,
                assertThrows(AppException.class, () -> service().adjustStopStatus(coordId, trip.getId(), rest.getId(),
                        new AdjustStopStatusRequest(StopStatus.PENDING, "Hoàn tác", null))).getErrorCode());

        // 12. Revert CUSTOMS -> PENDING clears actualArrival and writes STOP_REVERTED
        TripStatusLogResponse revertedToPending = service().adjustStopStatus(coordId, trip.getId(), customs.getId(),
                new AdjustStopStatusRequest(StopStatus.PENDING, "Nhập nhầm điểm dừng", null));
        assertEquals(TripLogStatus.STOP_REVERTED, revertedToPending.status());
        assertEquals(StopStatus.PENDING, revertedToPending.stopStatus());
        assertNull(customs.getActualArrival());
    }

    private static Trip trip(UUID coordId, TripStatus status) {
        User coord = new User();
        coord.setId(coordId);
        coord.setFullName("Điều Phối A");
        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode("ORD-ADJ-1");
        order.setCoordinator(coord);

        Trip trip = new Trip();
        trip.setId(UUID.randomUUID());
        trip.setOrder(order);
        trip.setStatus(status);
        trip.setActualStart(START);
        return trip;
    }

    private static TripStop stop(Trip trip, int seq, StopType type, String location, StopStatus status, Instant arrival) {
        TripStop s = new TripStop();
        s.setId(UUID.randomUUID());
        s.setTrip(trip);
        s.setSequenceNo(seq);
        s.setStopType(type);
        s.setLocationName(location);
        s.setStatus(status);
        s.setActualArrival(arrival);
        return s;
    }
}

