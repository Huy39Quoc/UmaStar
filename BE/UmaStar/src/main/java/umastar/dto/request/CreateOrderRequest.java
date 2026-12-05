package umastar.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import umastar.util.InputNormalizer;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Yêu cầu tạo đơn vận chuyển mới ({@code POST /api/v1/orders}). Loại đơn (nội địa/quốc tế) và mã đơn do hệ thống tự gán.
 */
public record CreateOrderRequest(

        @NotNull(message = "Vui lòng chọn quốc gia xuất phát")
        UUID originCountryId,

        @NotNull(message = "Vui lòng chọn thành phố xuất phát")
        UUID originCityId,

        @Size(max = 255, message = "Địa chỉ xuất phát tối đa 255 ký tự")
        String originAddress,

        @NotNull(message = "Vui lòng chọn quốc gia đến")
        UUID destCountryId,

        @NotNull(message = "Vui lòng chọn thành phố đến")
        UUID destCityId,

        @Size(max = 255, message = "Địa chỉ đến tối đa 255 ký tự")
        String destAddress,

        @NotNull(message = "Vui lòng chọn thời gian khởi hành mong muốn")
        Instant requestedDeparture,

        Instant requestedArrival,

        @Size(max = 5000, message = "Yêu cầu đặc biệt tối đa 5000 ký tự")
        String specialRequirements,

        @NotEmpty(message = "Đơn vận chuyển phải có ít nhất 1 con ngựa")
        List<@NotNull(message = "Thông tin ngựa không được để trống") @Valid CreateOrderHorseRequest> horses) {

    public CreateOrderRequest {
        originAddress = InputNormalizer.blankToNull(originAddress);
        destAddress = InputNormalizer.blankToNull(destAddress);
        specialRequirements = InputNormalizer.blankToNull(specialRequirements);
        if (horses != null) {
            horses = Collections.unmodifiableList(new ArrayList<>(horses));
        }
    }
}

