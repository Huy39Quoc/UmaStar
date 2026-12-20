package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.request.UpdateFinalCostRequest;
import umastar.dto.response.FinalCostResponse;
import umastar.service.OrderFinalCostService;

import java.util.UUID;

/** Chốt chi phí thực tế của đơn (Flow 6). */
@RestController
@RequestMapping("/api/v1/orders")
@Tag(name = "Order Final Cost", description = "Chốt chi phí thực tế — [LOGISTICS_MANAGER]")
public class OrderFinalCostController {

    private final OrderFinalCostService orderFinalCostService;

    public OrderFinalCostController(OrderFinalCostService orderFinalCostService) {
        this.orderFinalCostService = orderFinalCostService;
    }

    /** Manager chốt chi phí thực tế sau khi giao hàng. */
    @Operation(summary = "[LOGISTICS_MANAGER] Chốt chi phí thực tế của đơn",
            description = "Chỉ đơn DELIVERED hoặc COMPLETED (409). actualCost ≥ 0, tối đa 13 chữ số nguyên và 2 chữ số thập phân (400). "
                    + "Gọi lại sẽ thay thế giá trị đã chốt trước đó. Trả kèm quotedPrice để đối chiếu.")
    @PreAuthorize("hasRole('LOGISTICS_MANAGER')")
    @PatchMapping("/{id}/final-cost")
    public FinalCostResponse updateFinalCost(@PathVariable UUID id, @Valid @RequestBody UpdateFinalCostRequest request) {
        return orderFinalCostService.updateFinalCost(id, request);
    }
}
