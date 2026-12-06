package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.request.CancelOrderRequest;
import umastar.dto.request.CreateOrderRequest;
import umastar.dto.response.OrderResponse;
import umastar.dto.response.OrderSummaryResponse;
import umastar.dto.response.PageResponse;
import umastar.enums.OrderStatus;
import umastar.enums.TransportType;
import umastar.security.SecurityUtils;
import umastar.service.OrderService;

import java.time.LocalDate;
import java.util.UUID;

/** API đơn vận chuyển (Flow 1). */
@RestController
@RequestMapping("/api/v1/orders")
@Tag(name = "Orders", description = "Đơn vận chuyển — [CUSTOMER: đơn của mình; LOGISTICS_MANAGER, TRANSPORT_SPECIALIST, FLEET_COORDINATOR: xem mọi đơn]")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /** Tạo đơn vận chuyển mới (trạng thái PENDING); loại đơn và mã đơn do hệ thống tự gán. */
    @Operation(summary = "[CUSTOMER] Tạo đơn vận chuyển",
            description = "Quyền truy cập: Chỉ CUSTOMER. Hệ thống tự suy ra loại đơn (nội địa/quốc tế) và sinh mã đơn. "
                    + "Phải đặt trước tối thiểu theo cấu hình ORDER_MIN_ADVANCE_DAYS; ngựa phải thuộc khách hàng, không trùng lịch "
                    + "với đơn đang hoạt động khác và mỗi ngựa kèm 1–5 ảnh đã tải lên qua POST /api/v1/files/upload.")
    @PreAuthorize("hasRole('CUSTOMER')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createOrder(@Valid @RequestBody CreateOrderRequest request) {
        return orderService.createOrder(SecurityUtils.getCurrentUserId(), request);
    }

    /** Danh sách đơn có lọc; khách hàng chỉ thấy đơn của mình, nhân viên thấy mọi đơn. */
    @Operation(summary = "[CUSTOMER, LOGISTICS_MANAGER, TRANSPORT_SPECIALIST, FLEET_COORDINATOR] Danh sách đơn vận chuyển",
            description = "Quyền truy cập: CUSTOMER (chỉ đơn của mình), LOGISTICS_MANAGER, TRANSPORT_SPECIALIST, FLEET_COORDINATOR (mọi đơn, "
                    + "lọc thêm theo customerId). Lọc theo status, transportType, khoảng ngày khởi hành (departureFrom/departureTo, yyyy-MM-dd, "
                    + "theo ngày UTC) và keyword (mã đơn, tên khách hàng, tên/microchip ngựa). sort: createdAt, requestedDeparture, orderCode, "
                    + "status (mặc định mới nhất trước).")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'LOGISTICS_MANAGER', 'TRANSPORT_SPECIALIST', 'FLEET_COORDINATOR')")
    @GetMapping
    public PageResponse<OrderSummaryResponse> searchOrders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) TransportType transportType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate departureFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate departureTo,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort) {
        return orderService.searchOrders(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(), status,
                transportType, departureFrom, departureTo, keyword, customerId, page, size, sort);
    }

    /** Chi tiết đơn kèm ngựa và ảnh minh chứng; khách hàng chỉ xem được đơn của mình. */
    @Operation(summary = "[CUSTOMER, LOGISTICS_MANAGER, TRANSPORT_SPECIALIST, FLEET_COORDINATOR] Chi tiết đơn vận chuyển",
            description = "Quyền truy cập: CUSTOMER (chỉ đơn của mình, đơn người khác trả 404), LOGISTICS_MANAGER, TRANSPORT_SPECIALIST, FLEET_COORDINATOR.")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'LOGISTICS_MANAGER', 'TRANSPORT_SPECIALIST', 'FLEET_COORDINATOR')")
    @GetMapping("/{id}")
    public OrderResponse getOrder(@PathVariable UUID id) {
        return orderService.getOrder(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(), id);
    }

    /** Sửa đơn của mình khi còn PENDING; dùng cùng nội dung và cùng quy tắc kiểm tra như khi tạo đơn. */
    @Operation(summary = "[CUSTOMER] Sửa đơn vận chuyển",
            description = "Quyền truy cập: Chỉ CUSTOMER, chỉ đơn của mình (đơn người khác trả 404) và chỉ khi đơn còn PENDING (khác trả 409). "
                    + "Body giống POST /api/v1/orders và thay thế toàn bộ nội dung đơn; áp lại mọi quy tắc kiểm tra như lúc tạo.")
    @PreAuthorize("hasRole('CUSTOMER')")
    @PutMapping("/{id}")
    public OrderResponse updateOrder(@PathVariable UUID id, @Valid @RequestBody CreateOrderRequest request) {
        return orderService.updateOrder(SecurityUtils.getCurrentUserId(), id, request);
    }

    /** Hủy đơn kèm lý do bắt buộc; quyền hủy phụ thuộc role và trạng thái đơn. */
    @Operation(summary = "[CUSTOMER, LOGISTICS_MANAGER] Hủy đơn vận chuyển",
            description = "Quyền truy cập: CUSTOMER (chỉ đơn của mình, khi PENDING/APPROVED/DOC_PROCESSING; từ READY trả 403) và "
                    + "LOGISTICS_MANAGER (mọi đơn chưa vận chuyển; khách hàng nhận thông báo). Từ IN_TRANSIT trở đi trả 409. Bắt buộc có lý do.")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'LOGISTICS_MANAGER')")
    @PostMapping("/{id}/cancel")
    public OrderResponse cancelOrder(@PathVariable UUID id, @Valid @RequestBody CancelOrderRequest request) {
        return orderService.cancelOrder(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(), id, request);
    }
}
