package umastar.dto.response;

import java.util.UUID;

/** Thông tin một đầu tuyến (điểm đi hoặc điểm đến) của đơn vận chuyển. */
public record OrderPlaceResponse(
        UUID countryId,
        String countryName,
        UUID cityId,
        String cityName,
        String address) {
}

