package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.response.HorseConditionResponse;
import umastar.dto.response.TrackingIncidentResponse;
import umastar.dto.response.TrackingPointResponse;
import umastar.dto.response.TripStatusLogResponse;
import umastar.dto.response.TripStopResponse;
import umastar.dto.response.TripTrackingResponse;
import umastar.entity.Horse;
import umastar.entity.Incident;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripLocationLog;

import java.util.List;

/** Chuyển đổi dữ liệu theo dõi lộ trình sang DTO. Các thành phần con do service nạp sẵn; mapper chỉ ghép lại. */
@Component
public class TrackingMapper {

    public TrackingPointResponse toPoint(TripLocationLog log) {
        return new TrackingPointResponse(log.getLatitude(), log.getLongitude(), log.getSpeedKmh(), log.getHeading(), log.getRecordedAt());
    }

    public TrackingIncidentResponse toIncident(Incident incident) {
        Horse horse = incident.getHorse();
        return new TrackingIncidentResponse(
                incident.getId(),
                incident.getIncidentType(),
                incident.getSeverity(),
                incident.getStatus(),
                incident.getDescription(),
                incident.getLatitude(),
                incident.getLongitude(),
                horse == null ? null : horse.getId(),
                horse == null ? null : horse.getName(),
                incident.getReportedAt());
    }

    public TripTrackingResponse toTracking(Trip trip,
                                           List<TripStopResponse> stops,
                                           List<TripStatusLogResponse> statusLogs,
                                           List<TrackingPointResponse> path,
                                           boolean pathTruncated,
                                           List<TrackingIncidentResponse> openIncidents,
                                           List<HorseConditionResponse> latestHorseConditions) {
        TransportOrder order = trip.getOrder();
        return new TripTrackingResponse(
                trip.getId(),
                order.getId(),
                order.getOrderCode(),
                trip.getSequenceNo(),
                trip.getStatus(),
                trip.getVehicle().getCodeOrPlate(),
                trip.getPlannedStart(),
                trip.getPlannedEnd(),
                trip.getActualStart(),
                trip.getActualEnd(),
                trip.getCurrentLat(),
                trip.getCurrentLng(),
                trip.getLastLocationAt(),
                stops,
                statusLogs,
                path,
                pathTruncated,
                openIncidents,
                latestHorseConditions);
    }
}
