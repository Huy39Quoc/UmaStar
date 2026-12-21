package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.request.AdjustStopStatusRequest;
import umastar.dto.request.CreateTripStatusLogRequest;
import umastar.dto.request.UpdateTripLocationRequest;
import umastar.dto.response.TripLocationResponse;
import umastar.dto.response.TripResponse;
import umastar.dto.response.TripStatusLogResponse;
import umastar.security.SecurityUtils;
import umastar.service.TripExecutionService;
import umastar.service.TripLocationService;
import umastar.service.TripStopStatusService;

import java.util.UUID;

/** Thực hiện chuyến trên đường (Flow 4): thao tác của Tài xế / Escort được phân công. Gốc {@code /api/v1} vì các API đều theo chuyến. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Trip Execution", description = "Thực hiện chuyến — [DRIVER, ESCORT được phân công]")
public class TripExecutionController {

    private final TripExecutionService tripExecutionService;
    private final TripLocationService tripLocationService;
    private final TripStopStatusService tripStopStatusService;

    public TripExecutionController(TripExecutionService tripExecutionService, TripLocationService tripLocationService,
                                   TripStopStatusService tripStopStatusService) {
        this.tripExecutionService = tripExecutionService;
        this.tripLocationService = tripLocationService;
        this.tripStopStatusService = tripStopStatusService;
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

    /** Cập nhật vị trí GPS hiện tại của chuyến đang chạy. */
    @Operation(summary = "[DRIVER, ESCORT] Cập nhật vị trí GPS",
            description = "Quyền truy cập: DRIVER, ESCORT được phân công trên chuyến (khác trả 403). Chuyến phải DEPARTED/IN_TRANSIT (409). "
                    + "Gửi dày hơn 1 lần mỗi 10 giây (cấu hình được) trên cùng một chuyến trả 429. Cập nhật vị trí hiện tại của chuyến; lưu điểm vào lịch sử khi "
                    + "đã di chuyển ≥ 100 m hoặc ≥ 60 giây kể từ điểm lưu trước (historyRecorded). Chuyến không đi bằng AIR_STALL được tự phát hiện "
                    + "lệch tuyến (ROUTE_DEVIATION) và dừng bất thường (UNEXPECTED_STOP): tạo sự cố, thông báo Coordinator phụ trách và các Manager, "
                    + "có thời gian chờ; các cảnh báo vừa phát nằm trong alerts.")
    @PreAuthorize("hasAnyRole('DRIVER', 'ESCORT')")
    @PostMapping("/trips/{id}/location")
    public TripLocationResponse updateLocation(@PathVariable UUID id, @Valid @RequestBody UpdateTripLocationRequest request) {
        return tripLocationService.updateLocation(SecurityUtils.getCurrentUserId(), id, request);
    }

    /** Coordinator điều chỉnh thủ công trạng thái điểm dừng của chuyến đang chạy. */
    @Operation(summary = "[FLEET_COORDINATOR] Điều chỉnh trạng thái điểm dừng thủ công",
            description = "Quyền truy cập: Chỉ FLEET_COORDINATOR phụ trách đơn của chuyến (khác trả 403). Chuyến phải DEPARTED/IN_TRANSIT (409); không điều chỉnh điểm ORIGIN (400). "
                    + "Bắt buộc lý do (lưu vào ghi chú nhật ký, manual=true). Chuyển hợp lệ: PENDING → ARRIVED/SKIPPED; ARRIVED → CLEARED/PENDING; CLEARED → ARRIVED; "
                    + "SKIPPED → PENDING/ARRIVED (khác trả 409); CLEARED chỉ cho điểm CUSTOMS. Giữ thứ tự lộ trình (409): sang ARRIVED khi mọi điểm trước đã khác PENDING; "
                    + "về PENDING khi mọi điểm sau đang PENDING. occurredAt (mặc định bây giờ) không tương lai quá 5 phút và không trước giờ xuất phát/giờ đến điểm trước (400). "
                    + "Thành công: cập nhật điểm dừng, chuyến DEPARTED chuyển IN_TRANSIT khi sang ARRIVED/CLEARED, ghi nhật ký ARRIVED_STOP/CUSTOMS_CLEARED/STOP_SKIPPED/STOP_REVERTED.")
    @PreAuthorize("hasRole('FLEET_COORDINATOR')")
    @PatchMapping("/trips/{id}/stops/{stopId}/status")
    public TripStatusLogResponse adjustStopStatus(@PathVariable UUID id, @PathVariable UUID stopId,
                                                  @Valid @RequestBody AdjustStopStatusRequest request) {
        return tripStopStatusService.adjustStopStatus(SecurityUtils.getCurrentUserId(), id, stopId, request);
    }
}
