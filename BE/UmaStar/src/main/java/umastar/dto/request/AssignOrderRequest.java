package umastar.dto.request;

import java.util.UUID;

/**
 * Yêu cầu phân công lại người phụ trách đơn ({@code PATCH /api/v1/orders/{id}/assign}). Chỉ đổi người được gửi lên; phải gửi ít
 * nhất một trong hai (kiểm tra ở service). Vai trò và trạng thái của người được phân công do service kiểm tra.
 */
public record AssignOrderRequest(UUID specialistId, UUID coordinatorId) {
}
