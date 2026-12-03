package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.request.UpdateCustomerProfileRequest;
import umastar.dto.response.CustomerResponse;
import umastar.dto.response.PageResponse;
import umastar.enums.CustomerType;
import umastar.security.SecurityUtils;
import umastar.service.CustomerService;

import java.util.UUID;

/** API hồ sơ khách hàng: khách tự xem/sửa hồ sơ của mình, Logistics Manager xem danh sách khách hàng. */
@RestController
@RequestMapping("/api/v1/customers")
@Tag(name = "Customers", description = "Hồ sơ khách hàng — [CUSTOMER: hồ sơ của mình; LOGISTICS_MANAGER: danh sách]")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    /** Xem hồ sơ khách hàng của chính người dùng đang đăng nhập. */
    @Operation(summary = "[CUSTOMER] Xem hồ sơ khách hàng của tôi",
            description = "Quyền truy cập: Chỉ CUSTOMER (xem hồ sơ khách hàng của chính mình).")
    @PreAuthorize("hasRole('CUSTOMER')")
    @GetMapping("/profile")
    public CustomerResponse getMyProfile() {
        return customerService.getMyProfile(SecurityUtils.getCurrentUserId());
    }

    /** Cập nhật hồ sơ khách hàng: tên tổ chức bắt buộc, mã số thuế đúng định dạng nếu có, quốc gia phải tồn tại. */
    @Operation(summary = "[CUSTOMER] Cập nhật hồ sơ khách hàng của tôi",
            description = "Quyền truy cập: Chỉ CUSTOMER. Thay thế toàn bộ hồ sơ (taxCode, address, countryId để trống = xóa giá trị cũ); "
                    + "họ tên và số điện thoại sửa ở PUT /api/v1/profile.")
    @PreAuthorize("hasRole('CUSTOMER')")
    @PutMapping("/profile")
    public CustomerResponse updateMyProfile(@Valid @RequestBody UpdateCustomerProfileRequest request) {
        return customerService.updateMyProfile(SecurityUtils.getCurrentUserId(), request);
    }

    /** Danh sách khách hàng có lọc theo từ khóa (tên tổ chức, mã số thuế, họ tên, email), loại, quốc gia và phân trang. */
    @Operation(summary = "[LOGISTICS_MANAGER] Danh sách khách hàng",
            description = "Quyền truy cập: Chỉ LOGISTICS_MANAGER (lọc theo từ khóa, customerType, countryId và phân trang; "
                    + "sort: organizationName, customerType, createdAt).")
    @PreAuthorize("hasRole('LOGISTICS_MANAGER')")
    @GetMapping
    public PageResponse<CustomerResponse> searchCustomers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) CustomerType customerType,
            @RequestParam(required = false) UUID countryId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort) {
        return customerService.searchCustomers(keyword, customerType, countryId, page, size, sort);
    }

    /** Xem chi tiết một khách hàng theo ID (dành cho Logistics Manager). */
    @Operation(summary = "[LOGISTICS_MANAGER] Chi tiết khách hàng",
            description = "Quyền truy cập: Chỉ LOGISTICS_MANAGER.")
    @PreAuthorize("hasRole('LOGISTICS_MANAGER')")
    @GetMapping("/{id}")
    public CustomerResponse getCustomer(@PathVariable UUID id) {
        return customerService.getCustomer(id);
    }
}
