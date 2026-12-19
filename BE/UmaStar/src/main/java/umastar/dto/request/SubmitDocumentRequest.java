package umastar.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import umastar.enums.IssuingAgency;
import umastar.util.InputNormalizer;

/** Yêu cầu nộp giấy tờ lên cơ quan chức năng ({@code PATCH /api/v1/documents/{id}/submit}): bắt buộc cơ quan và mã hồ sơ do cơ quan cấp. */
public record SubmitDocumentRequest(

        @NotNull(message = "Vui lòng chọn cơ quan chức năng")
        IssuingAgency agency,

        @NotBlank(message = "Vui lòng nhập mã hồ sơ của cơ quan chức năng")
        @Size(max = 100, message = "Mã hồ sơ tối đa 100 ký tự")
        String agencyRefNo) {

    public SubmitDocumentRequest {
        agencyRefNo = InputNormalizer.trim(agencyRefNo);
    }
}
