package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.request.CreateTripStatusLogRequest;
import umastar.dto.response.TripResponse;
import umastar.dto.response.TripStatusLogResponse;
import umastar.security.SecurityUtils;
import umastar.service.TripExecutionService;

import java.util.UUID;

/** Thực hiện chuyến trên đường (Flow 4): thao tác của Tài xế / Escort được phân công. Gốc {@code /api/v1} vì các API đều theo chuyến. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Trip Execution", description = "Thực hiện chuyến — [DRIVER, ESCORT được phân công]")
public class TripExecutionController {

    private final TripExecutionService tripExecutionService;

    public TripExecutionController(TripExecutionService tripExecutionService) {
        this.tripExecutionService = tripExecutionService;
    }

    /** Bắt đầu chuyến đã xác nhận: chuyến DEPARTED, xe IN_USE, đơn IN_TRANSIT. */
    @Operation(summary = "[DRIVER, ESCORT] Bắt đầu chuyến",
            description = "Quyền truy cập: DRIVER, ESCORT được phân công trên chuyến (khác trả 403). Chuyến phải PLANNED (khác trả 409) và đã xác nhận (409); "
                    + "đơn phải READY hoặc đã IN_TRANSIT do chuyến khác của cùng đơn (409); phương tiện phải AVAILABLE (409). "
                    + "Thành công: chuyến DEPARTED + actualStart, xe IN_USE, đơn READY chuyển IN_TRANSIT, ghi nhật ký mốc DEPARTED, "
                    + "thông báo cho Coordinator phụ trách và Customer của đơn.")
    @PreAuthorize("hasAnyRole('DRIVER', 'ESCORT')")
    @PostMapping("/trips/{id}/start")
    public TripResponse startTrip(@PathVariable UUID id) {
        return tripExecutionService.startTrip(SecurityUtils.getCurrentUserId(), id);
    }

    /** Báo cáo mốc lộ trình (đến điểm dừng, thông quan); Coordinator có thể nhập thay. */
    @Operation(summary = "[DRIVER, ESCORT, FLEET_COORDINATOR] Báo cáo mốc lộ trình",
            description = "Quyền truy cập: DRIVER, ESCORT được phân công trên chuyến (khác trả 403), hoặc FLEET_COORDINATOR phụ trách đơn nhập thay (ghi manual=true). "
                    + "Chuyến phải DEPARTED/IN_TRANSIT (409). Chỉ nhận ARRIVED_STOP và CUSTOMS_CLEARED (DEPARTED/DELIVERED trả 400: do bắt đầu chuyến và bàn giao ghi). "
                    + "ARRIVED_STOP: điểm dừng còn PENDING và mọi điểm dừng trước đó đã được báo (409). CUSTOMS_CLEARED: chỉ điểm dừng CUSTOMS đã ARRIVED. "
                    + "Báo trùng mốc trả 409. reportedAt (mặc định bây giờ) không tương lai quá 5 phút, không quá 24 giờ trước, không trước giờ xuất phát; "
                    + "tọa độ phải đi cùng nhau. Thành công: cập nhật điểm dừng, chuyến DEPARTED chuyển IN_TRANSIT, ghi nhật ký.")
    @PreAuthorize("hasAnyRole('DRIVER', 'ESCORT', 'FLEET_COORDINATOR')")
    @PostMapping("/trips/{id}/status-logs")
    @ResponseStatus(HttpStatus.CREATED)
    public TripStatusLogResponse reportStatusLog(@PathVariable UUID id, @Valid @RequestBody CreateTripStatusLogRequest request) {
        return tripExecutionService.reportStatusLog(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(), id, request);
    }
}
