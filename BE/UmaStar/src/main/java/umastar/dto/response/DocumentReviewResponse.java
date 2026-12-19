package umastar.dto.response;

import umastar.enums.OrderStatus;

import java.util.UUID;

/**
 * Kết quả duyệt một giấy tờ, kèm trạng thái hiện tại của đơn để giao diện biết đơn đã tự chuyển sang READY (đủ 100% giấy tờ
 * được duyệt) hay vẫn đang DOC_PROCESSING.
 */
public record DocumentReviewResponse(LegalDocumentResponse document, UUID orderId, OrderStatus orderStatus) {
}
