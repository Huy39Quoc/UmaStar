package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.request.CreateRouteChangeRequest;
import umastar.dto.response.RouteChangeResponse;
import umastar.entity.Incident;
import umastar.entity.RouteChangeRequest;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.User;
import umastar.enums.ChangeRequestStatus;

/** Chuyển đổi Entity ↔ DTO cho yêu cầu đổi lộ trình. Mọi kiểm tra nghiệp vụ do service làm trước khi gọi vào đây. */
@Component
public class RouteChangeMapper {

    /** Dựng yêu cầu mới (PENDING); {@code oldRouteSummary} do service chụp từ lộ trình hiện tại của chuyến. */
    public RouteChangeRequest toNewRequest(Incident incident, Trip trip, User requester, String oldRouteSummary,
                                           CreateRouteChangeRequest request) {
        RouteChangeRequest entity = new RouteChangeRequest();
        entity.setTrip(trip);
        entity.setIncident(incident);
        entity.setReason(request.reason());
        entity.setOldRouteSummary(oldRouteSummary);
        entity.setNewRouteSummary(request.newRouteSummary());
        entity.setExtraCost(request.extraCost());
        entity.setNewEta(request.newEta());
        entity.setRequestedBy(requester);
        entity.setStatus(ChangeRequestStatus.PENDING);
        return entity;
    }

    public RouteChangeResponse toResponse(RouteChangeRequest r) {
        Trip trip = r.getTrip();
        TransportOrder order = trip.getOrder();
        Incident incident = r.getIncident();
        User requester = r.getRequestedBy();
        User approver = r.getApprovedBy();
        return new RouteChangeResponse(
                r.getId(),
                trip.getId(),
                trip.getSequenceNo(),
                order.getId(),
                order.getOrderCode(),
                incident == null ? null : incident.getId(),
                r.getReason(),
                r.getOldRouteSummary(),
                r.getNewRouteSummary(),
                r.getExtraCost(),
                r.getNewEta(),
                requester.getId(),
                requester.getFullName(),
                r.getCreatedAt(),
                r.getStatus(),
                approver == null ? null : approver.getId(),
                approver == null ? null : approver.getFullName(),
                r.getDecidedAt(),
                r.getDecisionNote());
    }
}
