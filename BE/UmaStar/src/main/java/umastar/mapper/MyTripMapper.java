package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.response.MyTripDetailResponse;
import umastar.dto.response.MyTripSummaryResponse;
import umastar.dto.response.TripHorseResponse;
import umastar.dto.response.TripTeammateResponse;
import umastar.entity.Horse;
import umastar.entity.OrderHorse;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.enums.AssignmentRole;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Dựng response "chuyến của tôi" cho Tài xế / Escort từ chuyến, phân công của chính họ và ngựa của đơn. */
@Component
public class MyTripMapper {

    private final TripMapper tripMapper;
    private final TripStopMapper tripStopMapper;

    public MyTripMapper(TripMapper tripMapper, TripStopMapper tripStopMapper) {
        this.tripMapper = tripMapper;
        this.tripStopMapper = tripStopMapper;
    }

    public MyTripSummaryResponse toSummary(Trip trip, AssignmentRole myRole, long horseCount) {
        return new MyTripSummaryResponse(
                trip.getId(),
                trip.getOrder().getId(),
                trip.getOrder().getOrderCode(),
                trip.getSequenceNo(),
                trip.getStatus(),
                trip.isConfirmed(),
                trip.getFlightNumber(),
                trip.getPlannedStart(),
                trip.getPlannedEnd(),
                trip.getActualStart(),
                trip.getActualEnd(),
                tripMapper.toVehicle(trip.getVehicle()),
                myRole,
                horseCount
        );
    }

    /** {@code mine} là phân công của người xem; các phân công còn lại thành danh sách đồng đội (tài xế trước, rồi theo tên). */
    public MyTripDetailResponse toDetail(Trip trip, TripAssignment mine, List<OrderHorse> orderHorses) {
        List<TripTeammateResponse> teammates = trip.getAssignments().stream()
                .filter(a -> mine.getId() != null ? !Objects.equals(a.getId(), mine.getId()) : a != mine)
                .sorted(Comparator.comparing(TripAssignment::getAssignmentRole)
                        .thenComparing(a -> a.getUser().getFullName(), Comparator.nullsLast(Comparator.naturalOrder())))
                .map(a -> new TripTeammateResponse(a.getUser().getId(), a.getUser().getFullName(), a.getUser().getPhone(), a.getAssignmentRole()))
                .toList();
        List<TripHorseResponse> horses = orderHorses.stream()
                .sorted(Comparator.comparing(OrderHorse::getStallNumber, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(oh -> oh.getHorse().getName(), Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toHorse)
                .toList();
        return new MyTripDetailResponse(
                trip.getId(),
                trip.getOrder().getId(),
                trip.getOrder().getOrderCode(),
                trip.getOrder().getTransportType(),
                trip.getSequenceNo(),
                trip.getStatus(),
                trip.isConfirmed(),
                trip.getConfirmedAt(),
                trip.getFlightNumber(),
                trip.getPlannedStart(),
                trip.getPlannedEnd(),
                trip.getActualStart(),
                trip.getActualEnd(),
                trip.getCancelReason(),
                tripMapper.toVehicle(trip.getVehicle()),
                mine.getAssignmentRole(),
                trip.getStops().stream().map(tripStopMapper::toStopResponse).toList(),
                horses,
                teammates
        );
    }

    private TripHorseResponse toHorse(OrderHorse orderHorse) {
        Horse horse = orderHorse.getHorse();
        return new TripHorseResponse(
                horse.getId(),
                horse.getName(),
                horse.getMicrochipNo(),
                horse.getBreed(),
                horse.getSex(),
                horse.getColor(),
                orderHorse.getStallNumber(),
                orderHorse.getSpecialNote(),
                orderHorse.getPreTransportNote(),
                horse.getHealthNotes()
        );
    }
}
