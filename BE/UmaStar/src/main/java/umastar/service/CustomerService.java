package umastar.service;

import umastar.dto.request.UpdateCustomerProfileRequest;
import umastar.dto.response.CustomerResponse;
import umastar.dto.response.PageResponse;
import umastar.enums.CustomerType;

import java.util.UUID;

/** Nghiệp vụ hồ sơ khách hàng: khách tự xem/sửa hồ sơ của mình, Logistics Manager xem danh sách. */
public interface CustomerService {

    /** Lấy hồ sơ khách hàng của tài khoản đang đăng nhập; không có hồ sơ thì báo CUSTOMER_NOT_FOUND. */
    CustomerResponse getMyProfile(UUID userId);

    /**
     * Cập nhật hồ sơ khách hàng của tài khoản đang đăng nhập. {@code countryId} (nếu có) phải là quốc gia tồn tại và
     * còn hoạt động (riêng quốc gia hiện tại của khách được giữ nguyên dù đã ngừng hoạt động).
     */
    CustomerResponse updateMyProfile(UUID userId, UpdateCustomerProfileRequest request);

    /**
     * Tìm kiếm / phân trang danh sách khách hàng theo từ khóa (tên tổ chức, mã số thuế, họ tên hoặc email tài khoản),
     * loại khách hàng và quốc gia.
     */
    PageResponse<CustomerResponse> searchCustomers(String keyword, CustomerType customerType, UUID countryId,
                                                   Integer page, Integer size, String sort);

    /** Quản trị: xem chi tiết hồ sơ khách hàng theo ID; không có thì báo CUSTOMER_NOT_FOUND. */
    CustomerResponse getCustomer(UUID customerId);
}
