package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.request.CreateHandoverRequest;
import umastar.dto.response.FinalCostResponse;
import umastar.dto.response.HandoverResponse;
import umastar.entity.Handover;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.User;

import java.time.Instant;

/** Chuyển đổi Entity ↔ DTO cho bàn giao và chốt chi phí. Mọi kiểm tra nghiệp vụ do service làm trước khi gọi vào đây. */
@Component
public class HandoverMapper {

    public Handover toNewHandover(Trip trip, User handedOverBy, Instant handedOverAt, String handoverLocation,
                                  CreateHandoverRequest request) {
        Handover handover = new Handover();
        handover.setTrip(trip);
        handover.setOrder(trip.getOrder());
        handover.setReceiverName(request.receiverName());
        handover.setReceiverPhone(request.receiverPhone());
        handover.setHandoverLocation(handoverLocation);
        handover.setHorseConditionOnArrival(request.horseConditionOnArrival());
        handover.setSignatureUrl(request.signatureUrl());
        handover.setPhotoUrl(request.photoUrl());
        handover.setHandedOverBy(handedOverBy);
        handover.setHandedOverAt(handedOverAt);
        handover.setConfirmedByCustomer(false);
        return handover;
    }

    public HandoverResponse toResponse(Handover h) {
        Trip trip = h.getTrip();
        TransportOrder order = h.getOrder();
        User by = h.getHandedOverBy();
        return new HandoverResponse(
                h.getId(),
                trip.getId(),
                trip.getSequenceNo(),
                order.getId(),
                order.getOrderCode(),
                order.getStatus(),
                h.getReceiverName(),
                h.getReceiverPhone(),
                h.getHandoverLocation(),
                h.getHorseConditionOnArrival(),
                h.getSignatureUrl(),
                h.getPhotoUrl(),
                by == null ? null : by.getId(),
                by == null ? null : by.getFullName(),
                h.getHandedOverAt(),
                h.isConfirmedByCustomer(),
                h.getConfirmedAt(),
                h.getRating(),
                h.getFeedback());
    }

    public FinalCostResponse toFinalCostResponse(TransportOrder order) {
        return new FinalCostResponse(order.getId(), order.getOrderCode(), order.getStatus(), order.getQuotedPrice(),
                order.getActualCost(), order.getCurrency());
    }
}
