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
 * Yêu cầu tạo quy định kiểm dịch ({@code POST /api/v1/regulations}).
 * {@code cityId} để trống nghĩa là quy định áp dụng toàn quốc. {@code requiredDocTypes} phải có ít nhất một loại
 * (kiểm tra ở tầng service để trả mã lỗi riêng REGULATION_DOCS_REQUIRED). {@code quarantineDays} và
 * {@code effectiveDate} là tùy chọn; ngày sai định dạng hoặc không có thật (VD 2026-02-30) bị từ chối ngay khi đọc JSON.
 */
public record CreateRegulationRequest(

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

        LocalDate effectiveDate) {

    public CreateRegulationRequest {
        checkpointName = InputNormalizer.blankToNull(checkpointName);
        description = InputNormalizer.blankToNull(description);
        requiredDocTypes = EnumSets.copyOf(requiredDocTypes, DocType.class);
    }
}
