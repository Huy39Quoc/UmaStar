package umastar.service;

import umastar.dto.request.CreateRegulationRequest;
import umastar.dto.request.UpdateRegulationRequest;
import umastar.dto.response.PageResponse;
import umastar.dto.response.RegulationResponse;
import umastar.enums.RequirementType;

import java.util.UUID;

/** Nghiệp vụ quản lý quy định kiểm dịch theo quốc gia / thành phố (Transport Specialist). */
public interface RegulationService {

    /** Tìm kiếm / phân trang quy định (kể cả đã vô hiệu hóa) theo quốc gia, thành phố, loại yêu cầu, trạng thái và từ khóa (cửa khẩu, mô tả). */
    PageResponse<RegulationResponse> searchRegulations(UUID countryId, UUID cityId, RequirementType requirementType,
                                                       Boolean active, String keyword,
                                                       Integer page, Integer size, String sort);

    /** @throws umastar.exception.AppException REGULATION_NOT_FOUND */
    RegulationResponse getRegulation(UUID regulationId);

    /**
     * Tạo quy định mới (luôn ở trạng thái hiệu lực), ghi người tạo vào {@code updatedBy}.
     *
     * @throws umastar.exception.AppException REGULATION_DOCS_REQUIRED nếu không có loại giấy tờ nào, COUNTRY_NOT_FOUND,
     *                                        CITY_NOT_FOUND, CITY_NOT_IN_COUNTRY nếu thành phố không thuộc quốc gia đã chọn
     */
    RegulationResponse createRegulation(UUID actorId, CreateRegulationRequest request);

    /**
     * Cập nhật toàn bộ quy định (kể cả đổi quốc gia/thành phố và kích hoạt lại bằng {@code active = true}).
     *
     * @throws umastar.exception.AppException REGULATION_NOT_FOUND và các lỗi như khi tạo
     */
    RegulationResponse updateRegulation(UUID actorId, UUID regulationId, UpdateRegulationRequest request);

    /** Xóa mềm (đặt {@code active = false}) và ghi người thực hiện; gọi lại trên quy định đã vô hiệu hóa vẫn thành công. */
    void deactivateRegulation(UUID actorId, UUID regulationId);
}
