package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.request.CreateIncidentRequest;
import umastar.dto.request.UpdateIncidentStatusRequest;
import umastar.dto.response.IncidentResponse;
import umastar.dto.response.PageResponse;
import umastar.enums.IncidentStatus;
import umastar.enums.IncidentType;
import umastar.enums.Severity;
import umastar.security.SecurityUtils;
import umastar.service.IncidentService;

import java.util.UUID;

/** Sự cố trên chuyến và xử lý khẩn cấp (Flow 5). Gốc {@code /api/v1} vì có API theo chuyến và API theo sự cố. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Incidents", description = "Sự cố & xử lý khẩn cấp — [DRIVER, ESCORT, FLEET_COORDINATOR báo; FLEET_COORDINATOR, LOGISTICS_MANAGER xử lý]")
public class IncidentController {

    private final IncidentService incidentService;

    public IncidentController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    /** Báo cáo sự cố trên chuyến đang chạy. */
    @Operation(summary = "[DRIVER, ESCORT, FLEET_COORDINATOR] Báo cáo sự cố",
            description = "Quyền truy cập: DRIVER/ESCORT được phân công trên chuyến, hoặc FLEET_COORDINATOR phụ trách đơn (khác trả 403). "
                    + "Chuyến phải DEPARTED hoặc IN_TRANSIT (409). Không nhận ROUTE_DEVIATION, UNEXPECTED_STOP (hệ thống tự phát hiện; 400). "
                    + "HORSE_MEDICAL bắt buộc horseId; ngựa phải thuộc đơn (400). latitude/longitude phải đi cùng nhau, bỏ trống thì lấy GPS cuối của chuyến. "
                    + "Tạo sự cố OPEN và thông báo Coordinator phụ trách + Manager (HIGH/CRITICAL báo cả Customer).")
    @PreAuthorize("hasAnyRole('DRIVER', 'ESCORT', 'FLEET_COORDINATOR')")
    @PostMapping("/trips/{id}/incidents")
    @ResponseStatus(HttpStatus.CREATED)
    public IncidentResponse reportIncident(@PathVariable UUID id, @Valid @RequestBody CreateIncidentRequest request) {
        return incidentService.reportIncident(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(), id, request);
    }

    /** Danh sách sự cố theo phạm vi quyền của người xem. */
    @Operation(summary = "[FLEET_COORDINATOR, LOGISTICS_MANAGER, DRIVER, ESCORT] Danh sách sự cố",
            description = "Phạm vi: LOGISTICS_MANAGER thấy tất cả; FLEET_COORDINATOR chỉ sự cố của đơn mình phụ trách; DRIVER/ESCORT chỉ sự cố của chuyến được phân công. "
                    + "Lọc tùy chọn: status, type, severity, tripId, orderId. Phân trang page, size (tối đa 100), sort theo reportedAt|severity|status|incidentType (vd. reportedAt,desc).")
    @PreAuthorize("hasAnyRole('FLEET_COORDINATOR', 'LOGISTICS_MANAGER', 'DRIVER', 'ESCORT')")
    @GetMapping("/incidents")
    public PageResponse<IncidentResponse> listIncidents(@RequestParam(required = false) IncidentStatus status,
                                                        @RequestParam(required = false) IncidentType type,
                                                        @RequestParam(required = false) Severity severity,
                                                        @RequestParam(required = false) UUID tripId,
                                                        @RequestParam(required = false) UUID orderId,
                                                        @RequestParam(required = false) Integer page,
                                                        @RequestParam(required = false) Integer size,
                                                        @RequestParam(required = false) String sort) {
        return incidentService.listIncidents(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(), status, type, severity,
                tripId, orderId, page, size, sort);
    }

    /** Chi tiết một sự cố. */
    @Operation(summary = "[FLEET_COORDINATOR, LOGISTICS_MANAGER, DRIVER, ESCORT] Chi tiết sự cố",
            description = "Quyền xem như danh sách: FLEET_COORDINATOR phải phụ trách đơn, DRIVER/ESCORT phải được phân công chuyến (khác trả 403). Không tồn tại trả 404.")
    @PreAuthorize("hasAnyRole('FLEET_COORDINATOR', 'LOGISTICS_MANAGER', 'DRIVER', 'ESCORT')")
    @GetMapping("/incidents/{id}")
    public IncidentResponse getIncident(@PathVariable UUID id) {
        return incidentService.getIncident(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(), id);
    }

    /** Đổi trạng thái sự cố OPEN → HANDLING → RESOLVED. */
    @Operation(summary = "[FLEET_COORDINATOR, LOGISTICS_MANAGER] Xử lý sự cố (đổi trạng thái)",
            description = "Quyền truy cập: LOGISTICS_MANAGER, hoặc FLEET_COORDINATOR phụ trách đơn (khác trả 403). Chỉ OPEN → HANDLING → RESOLVED, không bỏ bước (409). "
                    + "Chuyển RESOLVED bắt buộc resolutionNote (400); ghi người và thời điểm đóng. Thông báo người báo; đóng sự cố HIGH/CRITICAL báo cả Customer.")
    @PreAuthorize("hasAnyRole('FLEET_COORDINATOR', 'LOGISTICS_MANAGER')")
    @PatchMapping("/incidents/{id}/status")
    public IncidentResponse updateStatus(@PathVariable UUID id, @Valid @RequestBody UpdateIncidentStatusRequest request) {
        return incidentService.updateStatus(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(), id, request);
    }
}
