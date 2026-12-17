package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.dto.request.ReorderStopsRequest;
import umastar.dto.request.TripStopRequest;
import umastar.dto.response.TripStopResponse;
import umastar.entity.City;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripStop;
import umastar.entity.User;
import umastar.enums.StopType;
import umastar.enums.TripStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.TripStopMapper;
import umastar.repository.CityRepository;
import umastar.repository.TripRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TripStopServiceImplTest {

    private static final Instant START = Instant.parse("2026-12-20T08:00:00Z");
    private static final Instant END = Instant.parse("2026-12-20T20:00:00Z");

    @Mock
    private TripRepository tripRepository;
    @Mock
    private CityRepository cityRepository;

    private TripStopServiceImpl service() {
        return new TripStopServiceImpl(tripRepository, cityRepository, new TripStopMapper());
    }

    @Test
    void addStopResolvesPositionsValidatesRulesAndClearsConfirmation() {
        UUID coordId = UUID.randomUUID();
        Trip trip = trip(coordId, TripStatus.PLANNED);
        trip.setConfirmed(true);
        trip.setConfirmedAt(START.minusSeconds(60));

        City tokyo = city(UUID.randomUUID(), "Tokyo", true);
        City inactiveCity = city(UUID.randomUUID(), "OldTown", false);

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));
        when(cityRepository.findById(tokyo.getId())).thenReturn(Optional.of(tokyo));
        when(cityRepository.findById(inactiveCity.getId())).thenReturn(Optional.of(inactiveCity));
        when(tripRepository.saveAndFlush(trip)).thenReturn(trip);

        // 1. Add ORIGIN -> auto position 1, clears confirmation
        List<TripStopResponse> afterOrigin = service().addStop(coordId, trip.getId(),
                new TripStopRequest(StopType.ORIGIN, null, "Chuồng A", tokyo.getId(),
                        35.6762, 139.6503, START, START.plus(30, ChronoUnit.MINUTES), null));
        assignGeneratedIds(trip);
        assertEquals(1, afterOrigin.size());
        assertEquals(1, afterOrigin.get(0).sequenceNo());
        assertEquals(StopType.ORIGIN, afterOrigin.get(0).stopType());
        assertFalse(trip.isConfirmed());
        assertNull(trip.getConfirmedAt());

        // 2. Add DESTINATION -> auto end
        List<TripStopResponse> afterDest = service().addStop(coordId, trip.getId(),
                new TripStopRequest(StopType.DESTINATION, null, "Trường đua B", tokyo.getId(),
                        35.65, 139.70, END.minus(30, ChronoUnit.MINUTES), null, null));
        assignGeneratedIds(trip);
        assertEquals(2, afterDest.size());
        assertEquals(StopType.DESTINATION, afterDest.get(1).stopType());

        // 3. Add REST without sequenceNo -> inserted before DESTINATION (position 2), renumbered 1..3
        List<TripStopResponse> afterRest = service().addStop(coordId, trip.getId(),
                new TripStopRequest(StopType.REST, null, "Trạm nghỉ C", null,
                        null, null, START.plus(4, ChronoUnit.HOURS), START.plus(5, ChronoUnit.HOURS), null));
        assignGeneratedIds(trip);
        assertEquals(3, afterRest.size());
        assertEquals(List.of(StopType.ORIGIN, StopType.REST, StopType.DESTINATION),
                afterRest.stream().map(TripStopResponse::stopType).toList());
        assertEquals(List.of(1, 2, 3), afterRest.stream().map(TripStopResponse::sequenceNo).toList());

        // Inactive city -> 404 CITY_NOT_FOUND
        assertEquals(ErrorCode.CITY_NOT_FOUND,
                assertThrows(AppException.class, () -> service().addStop(coordId, trip.getId(),
                        new TripStopRequest(StopType.FUEL, null, "Trạm X", inactiveCity.getId(),
                                null, null, START.plus(2, ChronoUnit.HOURS), null, null))).getErrorCode());

        // Incomplete coordinates (latitude without longitude) -> 400 TRIP_STOP_INVALID
        assertEquals(ErrorCode.TRIP_STOP_INVALID,
                assertThrows(AppException.class, () -> service().addStop(coordId, trip.getId(),
                        new TripStopRequest(StopType.FUEL, null, "Trạm X", null,
                                35.6, null, START.plus(2, ChronoUnit.HOURS), null, null))).getErrorCode());

        // OTHER without customTypeName -> 400 TRIP_STOP_INVALID
        assertEquals(ErrorCode.TRIP_STOP_INVALID,
                assertThrows(AppException.class, () -> service().addStop(coordId, trip.getId(),
                        new TripStopRequest(StopType.OTHER, "   ", "Trạm Y", null,
                                null, null, START.plus(2, ChronoUnit.HOURS), null, null))).getErrorCode());

        // Duplicate ORIGIN -> 400 TRIP_STOP_INVALID
        assertEquals(ErrorCode.TRIP_STOP_INVALID,
                assertThrows(AppException.class, () -> service().addStop(coordId, trip.getId(),
                        new TripStopRequest(StopType.ORIGIN, null, "Origin 2", null,
                                null, null, START.plus(1, ChronoUnit.MINUTES), null, 2))).getErrorCode());

        // Arrival overlapping previousDeparture -> 400 TRIP_STOP_INVALID
        assertEquals(ErrorCode.TRIP_STOP_INVALID,
                assertThrows(AppException.class, () -> service().addStop(coordId, trip.getId(),
                        new TripStopRequest(StopType.FUEL, null, "Trạm Z", null,
                                null, null, START.plus(4, ChronoUnit.HOURS).plus(15, ChronoUnit.MINUTES), null, 3)))
                        .getErrorCode());
    }

    @Test
    void updateDeleteAndReorderStopsEnforceRules() {
        UUID coordId = UUID.randomUUID();
        Trip trip = trip(coordId, TripStatus.PLANNED);
        TripStop s1 = stop(UUID.randomUUID(), trip, 1, StopType.ORIGIN, "Điểm đi",
                START, START.plus(30, ChronoUnit.MINUTES));
        TripStop s2 = stop(UUID.randomUUID(), trip, 2, StopType.REST, "Nghỉ 1",
                START.plus(3, ChronoUnit.HOURS), START.plus(4, ChronoUnit.HOURS));
        TripStop s3 = stop(UUID.randomUUID(), trip, 3, StopType.CUSTOMS, "Hải quan",
                START.plus(6, ChronoUnit.HOURS), START.plus(7, ChronoUnit.HOURS));
        TripStop s4 = stop(UUID.randomUUID(), trip, 4, StopType.DESTINATION, "Điểm đến",
                END, null);
        trip.getStops().addAll(List.of(s1, s2, s3, s4));
        trip.setConfirmed(true);
        trip.setConfirmedAt(START);

        when(tripRepository.findWithDetailsById(trip.getId())).thenReturn(Optional.of(trip));
        when(tripRepository.saveAndFlush(trip)).thenReturn(trip);

        // Update s2 to OTHER with customTypeName
        List<TripStopResponse> updated = service().updateStop(coordId, trip.getId(), s2.getId(),
                new TripStopRequest(StopType.OTHER, "Bệnh viện thú y", "Trạm thú y", null,
                        10.7, 106.6, START.plus(2, ChronoUnit.HOURS), START.plus(3, ChronoUnit.HOURS), 1));
        assertEquals(StopType.OTHER, updated.get(1).stopType());
        assertEquals("Bệnh viện thú y", updated.get(1).customTypeName());
        assertEquals(2, updated.get(1).sequenceNo()); // PUT keeps existing sequenceNo
        assertFalse(trip.isConfirmed());

        // Reorder s3 before s2 with updated times
        List<TripStopResponse> reordered = service().reorderStops(coordId, trip.getId(), new ReorderStopsRequest(List.of(
                new ReorderStopsRequest.Item(s1.getId(), null, null),
                new ReorderStopsRequest.Item(s3.getId(), START.plus(2, ChronoUnit.HOURS), START.plus(3, ChronoUnit.HOURS)),
                new ReorderStopsRequest.Item(s2.getId(), START.plus(5, ChronoUnit.HOURS), START.plus(6, ChronoUnit.HOURS)),
                new ReorderStopsRequest.Item(s4.getId(), null, null)
        )));
        assertEquals(List.of(s1.getId(), s3.getId(), s2.getId(), s4.getId()),
                reordered.stream().map(TripStopResponse::id).toList());
        assertEquals(List.of(1, 2, 3, 4), reordered.stream().map(TripStopResponse::sequenceNo).toList());

        // Missing/duplicate stopId in reorder -> 400 TRIP_STOP_INVALID
        assertEquals(ErrorCode.TRIP_STOP_INVALID,
                assertThrows(AppException.class, () -> service().reorderStops(coordId, trip.getId(),
                        new ReorderStopsRequest(List.of(
                                new ReorderStopsRequest.Item(s1.getId(), null, null),
                                new ReorderStopsRequest.Item(s3.getId(), null, null),
                                new ReorderStopsRequest.Item(s3.getId(), null, null),
                                new ReorderStopsRequest.Item(s4.getId(), null, null)
                        )))).getErrorCode());

        // Delete middle stop -> remaining renumbered 1..3
        List<TripStopResponse> afterDelete = service().deleteStop(coordId, trip.getId(), s3.getId());
        assertEquals(List.of(s1.getId(), s2.getId(), s4.getId()),
                afterDelete.stream().map(TripStopResponse::id).toList());
        assertEquals(List.of(1, 2, 3), afterDelete.stream().map(TripStopResponse::sequenceNo).toList());

        // Delete non-existent stop -> 404 TRIP_STOP_NOT_FOUND
        assertEquals(ErrorCode.TRIP_STOP_NOT_FOUND,
                assertThrows(AppException.class, () -> service().deleteStop(coordId, trip.getId(), UUID.randomUUID()))
                        .getErrorCode());
    }

    private static void assignGeneratedIds(Trip trip) {
        for (TripStop stop : trip.getStops()) {
            if (stop.getId() == null) {
                stop.setId(UUID.randomUUID());
            }
        }
    }

    private static Trip trip(UUID coordId, TripStatus status) {
        User coord = new User();
        coord.setId(coordId);
        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setCoordinator(coord);

        Trip trip = new Trip();
        trip.setId(UUID.randomUUID());
        trip.setOrder(order);
        trip.setStatus(status);
        trip.setPlannedStart(START);
        trip.setPlannedEnd(END);
        return trip;
    }

    private static City city(UUID id, String name, boolean active) {
        City c = new City();
        c.setId(id);
        c.setName(name);
        c.setActive(active);
        return c;
    }

    private static TripStop stop(UUID id, Trip trip, int seq, StopType type, String location,
                                 Instant arrival, Instant departure) {
        TripStop s = new TripStop();
        s.setId(id);
        s.setTrip(trip);
        s.setSequenceNo(seq);
        s.setStopType(type);
        s.setLocationName(location);
        s.setPlannedArrival(arrival);
        s.setPlannedDeparture(departure);
        return s;
    }
}

