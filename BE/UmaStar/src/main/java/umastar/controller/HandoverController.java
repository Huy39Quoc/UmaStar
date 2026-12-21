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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.request.ConfirmHandoverRequest;
import umastar.dto.request.CreateHandoverRequest;
import umastar.dto.response.HandoverResponse;
import umastar.security.SecurityUtils;
import umastar.service.HandoverService;

import java.util.UUID;

/** Bàn giao & nghiệm thu (Flow 6). Gốc {@code /api/v1} vì có API theo chuyến và API theo biên bản. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Handovers", description = "Bàn giao & nghiệm thu — [DRIVER, ESCORT lập biên bản; CUSTOMER xác nhận & đánh giá]")
public class HandoverController {

    private final HandoverService handoverService;

    public HandoverController(HandoverService handoverService) {
        this.handoverService = handoverService;
    }

    /** Tài xế / Escort lập biên bản bàn giao khi chuyến đã đến điểm đích. */
    @Operation(summary = "[DRIVER, ESCORT] Lập biên bản bàn giao",
            description = "Quyền truy cập: DRIVER/ESCORT được phân công trên chuyến (khác trả 403). Chuyến phải IN_TRANSIT và điểm DESTINATION đã ARRIVED (409); "
                    + "mỗi chuyến một biên bản (409). receiverName, receiverPhone (SĐT Việt Nam), horseConditionOnArrival, signatureUrl (upload loại SIGNATURE), "
                    + "photoUrl (upload loại IMAGE) bắt buộc (400). Trong một giao dịch: chuyến DELIVERED + actualEnd, xe trả AVAILABLE, ghi mốc DELIVERED; "
                    + "đủ mọi chuyến DELIVERED thì đơn DELIVERED và thông báo Customer.")
    @PreAuthorize("hasAnyRole('DRIVER', 'ESCORT')")
    @PostMapping("/trips/{id}/handover")
    @ResponseStatus(HttpStatus.CREATED)
    public HandoverResponse createHandover(@PathVariable UUID id, @Valid @RequestBody CreateHandoverRequest request) {
        return handoverService.createHandover(SecurityUtils.getCurrentUserId(), id, request);
    }

    /** Xem biên bản bàn giao của chuyến (để Customer lấy mã biên bản cần xác nhận). */
    @Operation(summary = "[Mọi vai trò liên quan] Xem biên bản bàn giao của chuyến",
            description = "Quyền truy cập: CUSTOMER chủ đơn (khác trả 404), LOGISTICS_MANAGER, TRANSPORT_SPECIALIST, FLEET_COORDINATOR phụ trách đơn (khác 403), "
                    + "DRIVER/ESCORT được phân công (khác 403). Chưa có biên bản trả 404.")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'LOGISTICS_MANAGER', 'FLEET_COORDINATOR', 'TRANSPORT_SPECIALIST', 'DRIVER', 'ESCORT')")
    @GetMapping("/trips/{id}/handover")
    public HandoverResponse getHandoverByTrip(@PathVariable UUID id) {
        return handoverService.getHandoverByTrip(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(), id);
    }

    /** Customer xác nhận biên bản và đánh giá dịch vụ. */
    @Operation(summary = "[CUSTOMER] Xác nhận bàn giao & đánh giá",
            description = "Quyền truy cập: CUSTOMER chủ đơn (khác trả 404). Chỉ xác nhận một lần (409). rating 1–5 và feedback (tối đa 2000 ký tự) đều tùy chọn (400 nếu sai). "
                    + "Ghi confirmedAt; đơn chuyển COMPLETED khi đơn đang DELIVERED và mọi biên bản của đơn đã được xác nhận. Body có thể bỏ trống.")
    @PreAuthorize("hasRole('CUSTOMER')")
    @PostMapping("/handovers/{id}/confirm")
    public HandoverResponse confirmHandover(@PathVariable UUID id, @Valid @RequestBody(required = false) ConfirmHandoverRequest request) {
        return handoverService.confirmHandover(SecurityUtils.getCurrentUserId(), id, request);
    }
}
