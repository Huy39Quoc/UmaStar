package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.request.CreateTripRequest;
import umastar.dto.response.TripResponse;
import umastar.dto.response.TripVehicleResponse;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.User;
import umastar.entity.Vehicle;
import umastar.enums.TripStatus;

/** Chuyển đổi Entity ↔ DTO cho chuyến vận chuyển. Mọi kiểm tra nghiệp vụ do service làm trước khi gọi vào đây. */
@Component
public class TripMapper {

    /** Dựng chuyến mới ở trạng thái PLANNED, chưa xác nhận. */
    public Trip toNewTrip(CreateTripRequest request, TransportOrder order, Vehicle vehicle, int sequenceNo, User plannedBy) {
        Trip trip = new Trip();
        trip.setOrder(order);
        trip.setSequenceNo(sequenceNo);
        trip.setPlannedBy(plannedBy);
        trip.setStatus(TripStatus.PLANNED);
        trip.setConfirmed(false);
        applySchedule(trip, request, vehicle);
        return trip;
    }

    /** Ghi đè phương tiện, số hiệu chuyến bay và lịch dự kiến từ yêu cầu. */
    public void applySchedule(Trip trip, CreateTripRequest request, Vehicle vehicle) {
        trip.setVehicle(vehicle);
        trip.setFlightNumber(request.flightNumber());
        trip.setPlannedStart(request.plannedStart());
        trip.setPlannedEnd(request.plannedEnd());
    }

    public TripResponse toTripResponse(Trip trip) {
        TransportOrder order = trip.getOrder();
        User plannedBy = trip.getPlannedBy();
        return new TripResponse(
                trip.getId(),
                order.getId(),
                order.getOrderCode(),
                trip.getSequenceNo(),
                toVehicle(trip.getVehicle()),
                trip.getFlightNumber(),
                trip.getPlannedStart(),
                trip.getPlannedEnd(),
                trip.getActualStart(),
                trip.getActualEnd(),
                trip.getStatus(),
                trip.isConfirmed(),
                trip.getConfirmedAt(),
                trip.getCancelReason(),
                trip.getCancelledAt(),
                plannedBy == null ? null : plannedBy.getFullName(),
                trip.getCreatedAt(),
                trip.getUpdatedAt()
        );
    }

    private TripVehicleResponse toVehicle(Vehicle vehicle) {
        return new TripVehicleResponse(vehicle.getId(), vehicle.getVehicleType(), vehicle.getCodeOrPlate(),
                vehicle.getCapacityHorses(), vehicle.getCarrierName(), vehicle.getStatus());
    }
}
