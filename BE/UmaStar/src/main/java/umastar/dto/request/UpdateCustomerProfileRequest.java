package umastar.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import umastar.util.InputNormalizer;

import java.util.Locale;
import java.util.UUID;

/**
 * Yêu cầu cập nhật hồ sơ khách hàng ({@code PUT /api/v1/customers/profile}).
 * Thay thế toàn bộ các trường hồ sơ: {@code taxCode}, {@code address} và {@code countryId} để trống nghĩa là xóa giá trị cũ.
 * Họ tên và số điện thoại cá nhân sửa ở {@code PUT /api/v1/profile}; loại khách hàng chọn lúc đăng ký nên không đổi ở đây.
 * Mã số thuế được cắt khoảng trắng và viết hoa; chấp nhận chữ, số, dấu cách, {@code . - /} (4–50 ký tự) vì khách có thể ở nước ngoài.
 */
public record UpdateCustomerProfileRequest(

        @NotBlank(message = "Vui lòng nhập tên tổ chức hoặc tên khách hàng")
        @Size(max = 200, message = "Tên tổ chức tối đa 200 ký tự")
        String organizationName,

        @Pattern(regexp = "^[A-Za-z0-9][A-Za-z0-9 .\\-/]{2,48}[A-Za-z0-9]$",
                message = "Mã số thuế gồm 4–50 ký tự: chữ, số, dấu cách, '.', '-' hoặc '/'")
        String taxCode,

        @Size(max = 500, message = "Địa chỉ tối đa 500 ký tự")
        String address,

        UUID countryId) {

    public UpdateCustomerProfileRequest {
        organizationName = InputNormalizer.trim(organizationName);
        String tax = InputNormalizer.blankToNull(taxCode);
        taxCode = tax == null ? null : tax.toUpperCase(Locale.ROOT);
        address = InputNormalizer.blankToNull(address);
    }
}
