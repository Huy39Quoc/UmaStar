package umastar.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import umastar.util.InputNormalizer;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

/**
 * Yêu cầu duyệt đơn ({@code POST /api/v1/orders/{id}/approve}): báo giá (lớn hơn 0, tối đa 2 chữ số thập phân) kèm mã tiền tệ
 * 3 chữ cái (được cắt khoảng trắng và viết hoa), và hai người phụ trách. Vai trò và trạng thái của hai người này do service kiểm tra.
 */
public record ApproveOrderRequest(

        @NotNull(message = "Vui lòng nhập giá báo cho khách")
        @DecimalMin(value = "0.00", inclusive = false, message = "Giá báo phải lớn hơn 0")
        @Digits(integer = 13, fraction = 2, message = "Giá báo tối đa 13 chữ số nguyên và 2 chữ số thập phân")
        BigDecimal quotedPrice,

        @NotBlank(message = "Vui lòng nhập loại tiền tệ")
        @Pattern(regexp = "^[A-Z]{3}$", message = "Loại tiền tệ gồm đúng 3 chữ cái (ví dụ: USD, VND)")
        String currency,

        @NotNull(message = "Vui lòng chọn chuyên viên thủ tục & kiểm dịch phụ trách")
        UUID specialistId,

        @NotNull(message = "Vui lòng chọn điều phối viên đội xe phụ trách")
        UUID coordinatorId) {

    public ApproveOrderRequest {
        String code = InputNormalizer.blankToNull(currency);
        currency = code == null ? null : code.toUpperCase(Locale.ROOT);
    }
}
