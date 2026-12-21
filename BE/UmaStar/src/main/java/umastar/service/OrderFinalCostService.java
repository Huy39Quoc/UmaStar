package umastar.service;

import umastar.dto.request.UpdateFinalCostRequest;
import umastar.dto.response.FinalCostResponse;

import java.util.UUID;

/** Chốt chi phí thực tế của đơn sau khi giao hàng (Flow 6). */
public interface OrderFinalCostService {

    /**
     * Ghi chi phí thực tế của đơn. Chỉ đơn DELIVERED hoặc COMPLETED (ORDER_FINAL_COST_NOT_ALLOWED); đơn không tồn tại trả
     * ORDER_NOT_FOUND. Gọi lại sẽ thay thế giá trị đã chốt trước đó (để sửa sai sót).
     */
    FinalCostResponse updateFinalCost(UUID orderId, UpdateFinalCostRequest request);
}
