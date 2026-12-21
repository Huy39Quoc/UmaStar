package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.request.CreateIncidentRequest;
import umastar.dto.response.IncidentResponse;
import umastar.entity.Horse;
import umastar.entity.Incident;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.User;
import umastar.enums.IncidentStatus;

import java.time.Instant;

/** Chuyển đổi Entity ↔ DTO cho sự cố. Mọi kiểm tra nghiệp vụ do service làm trước khi gọi vào đây. */
@Component
public class IncidentMapper {

    /** Dựng sự cố mới (OPEN) từ báo cáo đã kiểm tra; tọa độ đã được service chọn (từ request hoặc GPS cuối của chuyến). */
    public Incident toNewIncident(Trip trip, Horse horse, User reporter, Instant reportedAt,
                                  CreateIncidentRequest request, Double latitude, Double longitude) {
        Incident incident = new Incident();
        incident.setTrip(trip);
        incident.setHorse(horse);
        incident.setIncidentType(request.incidentType());
        incident.setSeverity(request.severity());
        incident.setDescription(request.description());
        incident.setPhotoUrl(request.photoUrl());
        incident.setLatitude(latitude);
        incident.setLongitude(longitude);
        incident.setReportedBy(reporter);
        incident.setReportedAt(reportedAt);
        incident.setStatus(IncidentStatus.OPEN);
        return incident;
    }

    public IncidentResponse toResponse(Incident incident) {
        Trip trip = incident.getTrip();
        TransportOrder order = trip.getOrder();
        Horse horse = incident.getHorse();
        User reporter = incident.getReportedBy();
        User resolver = incident.getResolvedBy();
        return new IncidentResponse(
                incident.getId(),
                trip.getId(),
                trip.getSequenceNo(),
                order.getId(),
                order.getOrderCode(),
                horse == null ? null : horse.getId(),
                horse == null ? null : horse.getName(),
                incident.getIncidentType(),
                incident.getSeverity(),
                incident.getStatus(),
                incident.getDescription(),
                incident.getPhotoUrl(),
                incident.getLatitude(),
                incident.getLongitude(),
                reporter.getId(),
                reporter.getFullName(),
                incident.getReportedAt(),
                resolver == null ? null : resolver.getId(),
                resolver == null ? null : resolver.getFullName(),
                incident.getResolvedAt(),
                incident.getResolutionNote());
    }
}
