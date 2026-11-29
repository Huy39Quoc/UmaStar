package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.request.CreateRegulationRequest;
import umastar.dto.request.UpdateRegulationRequest;
import umastar.dto.response.PageResponse;
import umastar.dto.response.RegulationResponse;
import umastar.enums.RequirementType;
import umastar.security.SecurityUtils;
import umastar.service.RegulationService;

import java.util.UUID;

/** API quản lý quy định kiểm dịch (chỉ dành cho Transport Specialist). */
@RestController
@RequestMapping("/api/v1/regulations")
@PreAuthorize("hasRole('TRANSPORT_SPECIALIST')")
@Tag(name = "Regulations", description = "Quản lý quy định kiểm dịch — [Chỉ TRANSPORT_SPECIALIST]")
public class RegulationController {

    private final RegulationService regulationService;

    public RegulationController(RegulationService regulationService) {
        this.regulationService = regulationService;
    }

    /** Danh sách quy định (kể cả đã vô hiệu hóa) có lọc theo quốc gia, thành phố, loại yêu cầu, trạng thái, từ khóa và phân trang. */
    @Operation(summary = "[TRANSPORT_SPECIALIST] Danh sách quy định kiểm dịch",
            description = "Quyền truy cập: Chỉ TRANSPORT_SPECIALIST (xem cả quy định đang hiệu lực và đã vô hiệu hóa).")
    @GetMapping
    public PageResponse<RegulationResponse> searchRegulations(
            @RequestParam(required = false) UUID countryId,
            @RequestParam(required = false) UUID cityId,
            @RequestParam(required = false) RequirementType requirementType,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort) {
        return regulationService.searchRegulations(
                countryId, cityId, requirementType, active, keyword, page, size, sort);
    }

    /** Xem chi tiết một quy định theo ID (kể cả đã vô hiệu hóa). */
    @Operation(summary = "[TRANSPORT_SPECIALIST] Chi tiết quy định kiểm dịch",
            description = "Quyền truy cập: Chỉ TRANSPORT_SPECIALIST.")
    @GetMapping("/{id}")
    public RegulationResponse getRegulation(@PathVariable UUID id) {
        return regulationService.getRegulation(id);
    }

    /** Tạo quy định mới: quốc gia (và thành phố nếu có) phải tồn tại, phải có ít nhất một loại giấy tờ bắt buộc. */
    @Operation(summary = "[TRANSPORT_SPECIALIST] Tạo quy định kiểm dịch",
            description = "Quyền truy cập: Chỉ TRANSPORT_SPECIALIST.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RegulationResponse createRegulation(@Valid @RequestBody CreateRegulationRequest request) {
        return regulationService.createRegulation(SecurityUtils.getCurrentUserId(), request);
    }

    /** Cập nhật toàn bộ quy định; gửi {@code active = true} để kích hoạt lại quy định đã vô hiệu hóa. */
    @Operation(summary = "[TRANSPORT_SPECIALIST] Cập nhật quy định kiểm dịch",
            description = "Quyền truy cập: Chỉ TRANSPORT_SPECIALIST.")
    @PutMapping("/{id}")
    public RegulationResponse updateRegulation(@PathVariable UUID id,
                                               @Valid @RequestBody UpdateRegulationRequest request) {
        return regulationService.updateRegulation(SecurityUtils.getCurrentUserId(), id, request);
    }

    /** Xóa mềm quy định: chỉ đặt {@code active = false}, dữ liệu vẫn được giữ lại. */
    @Operation(summary = "[TRANSPORT_SPECIALIST] Vô hiệu hóa quy định kiểm dịch (xóa mềm)",
            description = "Quyền truy cập: Chỉ TRANSPORT_SPECIALIST.")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateRegulation(@PathVariable UUID id) {
        regulationService.deactivateRegulation(SecurityUtils.getCurrentUserId(), id);
    }
}
