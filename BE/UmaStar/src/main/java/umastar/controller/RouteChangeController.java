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
import umastar.dto.request.CreateRouteChangeRequest;
import umastar.dto.request.DecideRouteChangeRequest;
import umastar.dto.response.PageResponse;
import umastar.dto.response.RouteChangeResponse;
import umastar.enums.ChangeRequestStatus;
import umastar.security.SecurityUtils;
import umastar.service.RouteChangeService;

import java.util.UUID;

/** Đổi lộ trình khẩn cấp (Flow 5). Gốc {@code /api/v1} vì có API theo sự cố và API theo yêu cầu đổi lộ trình. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Route Changes", description = "Đổi lộ trình khẩn cấp — [FLEET_COORDINATOR đề xuất; LOGISTICS_MANAGER duyệt]")
public class RouteChangeController {

    private final RouteChangeService routeChangeService;

    public RouteChangeController(RouteChangeService routeChangeService) {
        this.routeChangeService = routeChangeService;
    }

    /** Coordinator đề xuất đổi lộ trình từ một sự cố. */
    @Operation(summary = "[FLEET_COORDINATOR] Đề xuất đổi lộ trình từ sự cố",
            description = "Quyền truy cập: FLEET_COORDINATOR phụ trách đơn (khác trả 403). Sự cố chưa RESOLVED (409); chuyến DEPARTED/IN_TRANSIT (409); newEta ở tương lai (400); "
                    + "mỗi chuyến tối đa một yêu cầu PENDING (409). extraCost bỏ trống = 0. Lộ trình hiện tại được chụp vào oldRouteSummary. Thông báo các Manager.")
    @PreAuthorize("hasRole('FLEET_COORDINATOR')")
    @PostMapping("/incidents/{id}/route-change")
    @ResponseStatus(HttpStatus.CREATED)
    public RouteChangeResponse proposeRouteChange(@PathVariable UUID id, @Valid @RequestBody CreateRouteChangeRequest request) {
        return routeChangeService.proposeRouteChange(SecurityUtils.getCurrentUserId(), id, request);
    }

    /** Manager duyệt đề xuất đổi lộ trình. */
    @Operation(summary = "[LOGISTICS_MANAGER] Duyệt đổi lộ trình",
            description = "Yêu cầu phải PENDING (409), chuyến còn đang chạy (409) và newEta chưa qua (400). Trong một giao dịch: plannedEnd của chuyến và giờ đến dự kiến của điểm DESTINATION "
                    + "đổi thành newEta, yêu cầu thành APPROVED (giữ extraCost làm chi phí phát sinh đã duyệt). Thông báo Coordinator đề xuất, Customer và Tài xế/Escort. Body (decisionNote) tùy chọn.")
    @PreAuthorize("hasRole('LOGISTICS_MANAGER')")
    @PostMapping("/route-changes/{id}/approve")
    public RouteChangeResponse approve(@PathVariable UUID id, @Valid @RequestBody(required = false) DecideRouteChangeRequest request) {
        return routeChangeService.approve(SecurityUtils.getCurrentUserId(), id, request);
    }

    /** Manager từ chối đề xuất đổi lộ trình. */
    @Operation(summary = "[LOGISTICS_MANAGER] Từ chối đổi lộ trình",
            description = "Yêu cầu phải PENDING (409). decisionNote bắt buộc (400). Thông báo Coordinator đề xuất.")
    @PreAuthorize("hasRole('LOGISTICS_MANAGER')")
    @PostMapping("/route-changes/{id}/reject")
    public RouteChangeResponse reject(@PathVariable UUID id, @Valid @RequestBody DecideRouteChangeRequest request) {
        return routeChangeService.reject(SecurityUtils.getCurrentUserId(), id, request);
    }

    /** Danh sách yêu cầu đổi lộ trình (để Manager tìm yêu cầu chờ duyệt). */
    @Operation(summary = "[LOGISTICS_MANAGER, FLEET_COORDINATOR] Danh sách yêu cầu đổi lộ trình",
            description = "Phạm vi: LOGISTICS_MANAGER thấy tất cả; FLEET_COORDINATOR chỉ yêu cầu thuộc đơn mình phụ trách. Lọc tùy chọn: status, tripId, incidentId. "
                    + "Phân trang page, size (tối đa 100), sort theo createdAt|status|newEta (vd. createdAt,desc).")
    @PreAuthorize("hasAnyRole('LOGISTICS_MANAGER', 'FLEET_COORDINATOR')")
    @GetMapping("/route-changes")
    public PageResponse<RouteChangeResponse> listRouteChanges(@RequestParam(required = false) ChangeRequestStatus status,
                                                              @RequestParam(required = false) UUID tripId,
                                                              @RequestParam(required = false) UUID incidentId,
                                                              @RequestParam(required = false) Integer page,
                                                              @RequestParam(required = false) Integer size,
                                                              @RequestParam(required = false) String sort) {
        return routeChangeService.listRouteChanges(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(), status, tripId,
                incidentId, page, size, sort);
    }
}
