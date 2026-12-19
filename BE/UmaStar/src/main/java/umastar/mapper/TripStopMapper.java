package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.request.TripStopRequest;
import umastar.dto.response.TripStopResponse;
import umastar.entity.City;
import umastar.entity.Trip;
import umastar.entity.TripStop;
import umastar.enums.StopStatus;
import umastar.enums.StopType;

/** Chuyển đổi Entity ↔ DTO cho điểm dừng của chuyến. */
@Component
public class TripStopMapper {

    /** Dựng điểm dừng mới (chưa có số thứ tự; service gán) ở trạng thái PENDING. */
    public TripStop toNewStop(TripStopRequest request, Trip trip, City city) {
        TripStop stop = new TripStop();
        stop.setTrip(trip);
        stop.setStatus(StopStatus.PENDING);
        applyStop(stop, request, city);
        return stop;
    }

    /** Ghi đè nội dung điểm dừng từ yêu cầu; {@code customTypeName} chỉ được giữ khi loại là OTHER. */
    public void applyStop(TripStop stop, TripStopRequest request, City city) {
        stop.setStopType(request.stopType());
        stop.setCustomTypeName(request.stopType() == StopType.OTHER ? request.customTypeName() : null);
        stop.setLocationName(request.locationName());
        stop.setCity(city);
        stop.setLatitude(request.latitude());
        stop.setLongitude(request.longitude());
        stop.setPlannedArrival(request.plannedArrival());
        stop.setPlannedDeparture(request.plannedDeparture());
    }

    public TripStopResponse toStopResponse(TripStop stop) {
        City city = stop.getCity();
        return new TripStopResponse(
                stop.getId(),
                stop.getSequenceNo(),
                stop.getStopType(),
                stop.getCustomTypeName(),
                stop.getLocationName(),
                city == null ? null : city.getId(),
                city == null ? null : city.getName(),
                stop.getLatitude(),
                stop.getLongitude(),
                stop.getPlannedArrival(),
                stop.getPlannedDeparture(),
                stop.getActualArrival(),
                stop.getActualDeparture(),
                stop.getStatus()
        );
    }
}
