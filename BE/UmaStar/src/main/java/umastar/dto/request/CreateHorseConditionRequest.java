package umastar.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import umastar.enums.HorseCondition;
import umastar.enums.HorseConditionStage;
import umastar.util.InputNormalizer;

import java.util.List;
import java.util.UUID;

/**
 * Ghi một bản nhật ký sức khỏe cho một con ngựa trên chuyến ({@code POST /api/v1/trips/{id}/horse-conditions}).
 * {@code note} bắt buộc khi tình trạng khác {@code STABLE} (kiểm tra ở service); {@code photoUrls} là URL ảnh đã tải lên qua
 * {@code POST /api/v1/files/upload}, tối đa 5 ảnh. Chuỗi rỗng được chuẩn hóa về {@code null}.
 */
public record CreateHorseConditionRequest(

        @NotNull(message = "Vui lòng chọn ngựa")
        UUID horseId,

        @NotNull(message = "Vui lòng chọn thời điểm ghi nhận")
        HorseConditionStage stage,

        @NotNull(message = "Vui lòng chọn tình trạng của ngựa")
        HorseCondition condition,

        @Size(max = 1000, message = "Ghi chú tối đa 1000 ký tự")
        String note,

        @Size(max = 5, message = "Tối đa 5 ảnh cho mỗi lần ghi nhận")
        List<@Size(max = 500, message = "Đường dẫn ảnh tối đa 500 ký tự") String> photoUrls) {

    public CreateHorseConditionRequest {
        note = InputNormalizer.blankToNull(note);
        photoUrls = photoUrls == null
                ? List.of()
                : photoUrls.stream().map(InputNormalizer::blankToNull).filter(u -> u != null).toList();
    }
}
