package umastar.service;

import umastar.dto.response.OrderDocumentChecklistResponse;
import umastar.enums.Role;

import java.util.UUID;

/** Nghiệp vụ giấy tờ pháp lý của đơn vận chuyển (Flow 2). Quyền theo role do controller kiểm tra, service lo phạm vi dữ liệu. */
public interface LegalDocumentService {

    /**
     * Checklist giấy tờ của một đơn, nhóm theo ngựa. Khách hàng chỉ xem được đơn của mình (đơn của người khác hoặc không tồn tại
     * đều báo ORDER_NOT_FOUND); nhân viên xem được mọi đơn.
     */
    OrderDocumentChecklistResponse getOrderDocuments(UUID userId, Role role, UUID orderId);
}
