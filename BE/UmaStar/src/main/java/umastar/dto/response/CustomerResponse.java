package umastar.dto.response;

import umastar.enums.CustomerType;

import java.time.Instant;
import java.util.UUID;

/**
 * Hồ sơ khách hàng trả ra cho API: gộp thông tin tài khoản ({@code fullName}, {@code email}, {@code phone})
 * với thông tin tổ chức. {@code country} là {@code null} khi khách chưa chọn quốc gia.
 */
public record CustomerResponse(
        UUID id,
        UUID userId,
        String fullName,
        String email,
        String phone,
        String organizationName,
        CustomerType customerType,
        String taxCode,
        String address,
        CountryResponse country,
        Instant createdAt,
        Instant updatedAt) {
}
