package umastar.dto.response;

import umastar.enums.OrderStatus;

import java.util.List;
import java.util.UUID;

/**
 * Checklist giấy tờ của cả đơn, nhóm theo ngựa. Các bộ đếm tính trên toàn đơn: {@code missingCount} là số giấy tờ chưa nộp
 * lần nào, {@code rejectedCount} là số giấy tờ đang bị từ chối chờ nộp lại. {@code complete} là {@code true} khi mọi giấy tờ
 * đã được duyệt (hoặc đơn không cần giấy tờ nào).
 */
public record OrderDocumentChecklistResponse(
        UUID orderId,
        String orderCode,
        OrderStatus orderStatus,
        int totalCount,
        int approvedCount,
        int missingCount,
        int rejectedCount,
        boolean complete,
        List<HorseDocumentsResponse> horses) {
}
