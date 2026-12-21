package umastar.dto.response;

import umastar.enums.ChangeRequestStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Yêu cầu đổi lộ trình khẩn cấp và kết quả duyệt (nếu đã xử lý). */
public record RouteChangeResponse(
        UUID id,
        UUID tripId,
        int tripSequenceNo,
        UUID orderId,
        String orderCode,
        UUID incidentId,
        String reason,
        String oldRouteSummary,
        String newRouteSummary,
        BigDecimal extraCost,
        Instant newEta,
        UUID requestedById,
        String requestedByName,
        Instant requestedAt,
        ChangeRequestStatus status,
        UUID approvedById,
        String approvedByName,
        Instant decidedAt,
        String decisionNote) {
}
