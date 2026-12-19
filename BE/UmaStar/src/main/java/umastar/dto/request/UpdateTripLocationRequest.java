package umastar.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/** Vị trí GPS hiện tại của chuyến ({@code POST /api/v1/trips/{id}/location}). Tốc độ và hướng là tùy chọn. */
public record UpdateTripLocationRequest(

        @NotNull(message = "Vui lòng nhập vĩ độ")
        @DecimalMin(value = "-90.0", message = "Vĩ độ phải từ -90 đến 90")
        @DecimalMax(value = "90.0", message = "Vĩ độ phải từ -90 đến 90")
        Double latitude,

        @NotNull(message = "Vui lòng nhập kinh độ")
        @DecimalMin(value = "-180.0", message = "Kinh độ phải từ -180 đến 180")
        @DecimalMax(value = "180.0", message = "Kinh độ phải từ -180 đến 180")
        Double longitude,

        @DecimalMin(value = "0.0", message = "Tốc độ không được âm")
        Double speedKmh,

        @DecimalMin(value = "0.0", message = "Hướng di chuyển phải từ 0 đến 360 độ")
        @DecimalMax(value = "360.0", message = "Hướng di chuyển phải từ 0 đến 360 độ")
        Double heading) {
}
