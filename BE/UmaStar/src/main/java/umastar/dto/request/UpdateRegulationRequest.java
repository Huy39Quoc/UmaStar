package umastar.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import umastar.enums.DocType;
import umastar.enums.RequirementType;
import umastar.util.EnumSets;
import umastar.util.InputNormalizer;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/**
 * Yêu cầu cập nhật toàn bộ quy định ({@code PUT /api/v1/regulations/{id}}); cùng quy tắc với tạo mới.
 * {@code active} bắt buộc: gửi {@code true} để kích hoạt lại quy định đã bị vô hiệu hóa (xóa mềm).
 */
public record UpdateRegulationRequest(

        @NotNull(message = "Vui lòng chọn quốc gia áp dụng")
        UUID countryId,

        UUID cityId,

        @Size(max = 200, message = "Tên cửa khẩu/điểm kiểm tra tối đa 200 ký tự")
        String checkpointName,

        @NotNull(message = "Vui lòng chọn loại yêu cầu (HEALTH, QUARANTINE hoặc CUSTOMS)")
        RequirementType requirementType,

        @Size(max = 5000, message = "Mô tả tối đa 5000 ký tự")
        String description,

        Set<DocType> requiredDocTypes,

        @Min(value = 0, message = "Số ngày kiểm dịch không được âm")
        Integer quarantineDays,

        LocalDate effectiveDate,

        @NotNull(message = "Vui lòng cho biết quy định có đang hiệu lực hay không")
        Boolean active) {

    public UpdateRegulationRequest {
        checkpointName = InputNormalizer.blankToNull(checkpointName);
        description = InputNormalizer.blankToNull(description);
        requiredDocTypes = EnumSets.copyOf(requiredDocTypes, DocType.class);
    }
}
