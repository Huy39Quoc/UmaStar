package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.request.CreateHorseConditionRequest;
import umastar.dto.response.HorseConditionResponse;
import umastar.dto.response.PageResponse;
import umastar.enums.HorseConditionStage;
import umastar.security.SecurityUtils;
import umastar.service.HorseConditionService;

import java.util.UUID;

/** Nhật ký sức khỏe ngựa trên chuyến (Flow 4). Gốc {@code /api/v1} vì các API đều theo chuyến. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Horse Conditions", description = "Nhật ký sức khỏe ngựa — [DRIVER, ESCORT ghi; các bên liên quan xem]")
public class HorseConditionController {

    private final HorseConditionService horseConditionService;

    public HorseConditionController(HorseConditionService horseConditionService) {
        this.horseConditionService = horseConditionService;
    }

    /** Tài xế / Escort được phân công ghi tình trạng sức khỏe của một con ngựa. */
    @Operation(summary = "[DRIVER, ESCORT] Ghi nhật ký sức khỏe ngựa",
            description = "Quyền truy cập: DRIVER, ESCORT được phân công trên chuyến (khác trả 403). Ngựa phải thuộc đơn của chuyến (400). "
                    + "stage phải khớp trạng thái chuyến (409): PRE_DEPARTURE khi PLANNED/DEPARTED; IN_TRANSIT, ON_ARRIVAL khi DEPARTED/IN_TRANSIT. "
                    + "NOT_EATING, STRESSED, CLIMATE_CHANGE bắt buộc note (400). Tối đa 5 ảnh, mỗi ảnh là URL do API upload ảnh của hệ thống sinh ra (400). "
                    + "Tình trạng khác STABLE: thông báo cho Coordinator phụ trách đơn và các Manager.")
    @PreAuthorize("hasAnyRole('DRIVER', 'ESCORT')")
    @PostMapping("/trips/{id}/horse-conditions")
    @ResponseStatus(HttpStatus.CREATED)
    public HorseConditionResponse recordCondition(@PathVariable UUID id, @Valid @RequestBody CreateHorseConditionRequest request) {
        return horseConditionService.recordCondition(SecurityUtils.getCurrentUserId(), id, request);
    }

    /** Xem nhật ký sức khỏe ngựa của chuyến. */
    @Operation(summary = "[Mọi vai trò liên quan] Xem nhật ký sức khỏe ngựa của chuyến",
            description = "Quyền truy cập: CUSTOMER chủ đơn (khác trả 404), LOGISTICS_MANAGER, TRANSPORT_SPECIALIST, FLEET_COORDINATOR phụ trách đơn (khác 403), "
                    + "DRIVER/ESCORT được phân công (khác 403). Mới nhất trước; lọc tùy chọn theo horseId, stage; phân trang page, size (tối đa 100), "
                    + "sort theo recordedAt|stage|condition (vd. recordedAt,desc).")
    @PreAuthorize("hasAnyRole('LOGISTICS_MANAGER', 'TRANSPORT_SPECIALIST', 'FLEET_COORDINATOR', 'DRIVER', 'ESCORT', 'CUSTOMER')")
    @GetMapping("/trips/{id}/horse-conditions")
    public PageResponse<HorseConditionResponse> listConditions(@PathVariable UUID id,
                                                               @RequestParam(required = false) UUID horseId,
                                                               @RequestParam(required = false) HorseConditionStage stage,
                                                               @RequestParam(required = false) Integer page,
                                                               @RequestParam(required = false) Integer size,
                                                               @RequestParam(required = false) String sort) {
        return horseConditionService.listConditions(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(), id,
                horseId, stage, page, size, sort);
    }
}
