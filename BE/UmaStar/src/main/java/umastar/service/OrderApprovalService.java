package umastar.service;

import umastar.dto.request.ApproveOrderRequest;
import umastar.dto.request.AssignOrderRequest;
import umastar.dto.request.RejectOrderRequest;
import umastar.dto.response.OrderResponse;

import java.util.UUID;

/** Nghiệp vụ duyệt, từ chối và phân công phụ trách đơn vận chuyển (Flow 1, dành cho Logistics Manager). */
public interface OrderApprovalService {

    /**
     * Duyệt đơn PENDING: ghi giá báo, người duyệt và thời điểm duyệt, phân công Specialist và Coordinator, tự sinh giấy tờ
     * {@code MISSING} (mỗi ngựa × mỗi loại giấy tờ bắt buộc theo quy định đang áp dụng cho điểm đến) rồi chuyển đơn sang
     * DOC_PROCESSING, hoặc READY nếu điểm đến không yêu cầu giấy tờ nào. Khách hàng, Specialist và Coordinator đều được thông báo.
     */
    OrderResponse approveOrder(UUID managerId, UUID orderId, ApproveOrderRequest request);

    /** Từ chối đơn PENDING kèm lý do bắt buộc; khách hàng được thông báo. */
    OrderResponse rejectOrder(UUID orderId, RejectOrderRequest request);

    /**
     * Đổi người phụ trách của đơn đã duyệt và chưa kết thúc (ORDER_NOT_ASSIGNABLE nếu đơn còn PENDING hoặc đã kết thúc).
     * Chỉ đổi người được gửi lên và chỉ thông báo cho người thực sự mới được giao.
     */
    OrderResponse assignOrder(UUID orderId, AssignOrderRequest request);
}
