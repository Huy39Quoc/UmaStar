package umastar.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import umastar.util.InputNormalizer;
import umastar.validation.ValidPhone;

/**
 * Lập biên bản bàn giao khi chuyến đã đến điểm đích ({@code POST /api/v1/trips/{id}/handover}). {@code signatureUrl} là ảnh chữ ký
 * người nhận và {@code photoUrl} là ảnh bàn giao, cả hai phải do API upload của hệ thống sinh ra ({@code /api/v1/files/upload} với
 * loại SIGNATURE / IMAGE). {@code handoverLocation} bỏ trống thì lấy tên điểm đích của chuyến.
 */
public record CreateHandoverRequest(

        @NotBlank(message = "Vui lòng nhập tên người nhận")
        @Size(max = 150, message = "Tên người nhận tối đa 150 ký tự")
        String receiverName,

        @NotBlank(message = "Vui lòng nhập số điện thoại người nhận")
        @ValidPhone
        String receiverPhone,

        @Size(max = 255, message = "Địa điểm bàn giao tối đa 255 ký tự")
        String handoverLocation,

        @NotBlank(message = "Vui lòng mô tả tình trạng ngựa khi đến nơi")
        @Size(max = 2000, message = "Tình trạng ngựa khi đến nơi tối đa 2000 ký tự")
        String horseConditionOnArrival,

        @NotBlank(message = "Vui lòng đính kèm chữ ký người nhận")
        @Size(max = 500, message = "Đường dẫn chữ ký tối đa 500 ký tự")
        String signatureUrl,

        @NotBlank(message = "Vui lòng đính kèm ảnh bàn giao")
        @Size(max = 500, message = "Đường dẫn ảnh tối đa 500 ký tự")
        String photoUrl) {

    public CreateHandoverRequest {
        receiverName = InputNormalizer.blankToNull(receiverName);
        receiverPhone = InputNormalizer.blankToNull(receiverPhone);
        handoverLocation = InputNormalizer.blankToNull(handoverLocation);
        horseConditionOnArrival = InputNormalizer.blankToNull(horseConditionOnArrival);
        signatureUrl = InputNormalizer.blankToNull(signatureUrl);
        photoUrl = InputNormalizer.blankToNull(photoUrl);
    }
}
