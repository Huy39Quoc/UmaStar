package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.request.CancelTripRequest;
import umastar.dto.request.CreateTripRequest;
import umastar.dto.response.TripResponse;
import umastar.security.SecurityUtils;
import umastar.service.TripService;

import java.util.UUID;

/** API lập kế hoạch chuyến vận chuyển (Flow 3). Gốc {@code /api/v1} vì có cả API theo đơn ({@code /orders/{orderId}/trips}) lẫn theo chuyến ({@code /trips/{id}}). */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Trips", description = "Lập kế hoạch chuyến — [FLEET_COORDINATOR được phân công đơn]")
public class TripController {

    private final TripService tripService;

    public TripController(TripService tripService) {
        this.tripService = tripService;
    }

    /** Tạo chuyến cho đơn đã duyệt do chính mình phụ trách. */
    @Operation(summary = "[FLEET_COORDINATOR] Tạo chuyến cho đơn",
            description = "Quyền truy cập: Chỉ FLEET_COORDINATOR được phân công cho đơn (khác trả 403). Đơn phải APPROVED/DOC_PROCESSING/READY. "
                    + "Phương tiện phải AVAILABLE, đủ sức chứa cho số ngựa của đơn và không trùng lịch chuyến đang hoạt động khác; "
                    + "plannedStart không ở quá khứ và plannedEnd sau plannedStart. Chuyến mới ở trạng thái PLANNED, chưa xác nhận.")
    @PreAuthorize("hasRole('FLEET_COORDINATOR')")
    @PostMapping("/orders/{orderId}/trips")
    @ResponseStatus(HttpStatus.CREATED)
    public TripResponse createTrip(@PathVariable UUID orderId, @Valid @RequestBody CreateTripRequest request) {
        return tripService.createTrip(SecurityUtils.getCurrentUserId(), orderId, request);
    }

    /** Sửa chuyến còn PLANNED (thay thế toàn bộ phương tiện, số hiệu chuyến bay và lịch dự kiến). */
    @Operation(summary = "[FLEET_COORDINATOR] Sửa chuyến",
            description = "Quyền truy cập: Chỉ FLEET_COORDINATOR được phân công cho đơn của chuyến. Chỉ chuyến PLANNED (khác trả 409). Body giống tạo chuyến "
                    + "và áp lại mọi quy tắc; sửa chuyến đã xác nhận sẽ hủy xác nhận.")
    @PreAuthorize("hasRole('FLEET_COORDINATOR')")
    @PutMapping("/trips/{id}")
    public TripResponse updateTrip(@PathVariable UUID id, @Valid @RequestBody CreateTripRequest request) {
        return tripService.updateTrip(SecurityUtils.getCurrentUserId(), id, request);
    }

    /** Hủy chuyến PLANNED kèm lý do bắt buộc. */
    @Operation(summary = "[FLEET_COORDINATOR] Hủy chuyến",
            description = "Quyền truy cập: Chỉ FLEET_COORDINATOR được phân công cho đơn của chuyến. Chỉ chuyến PLANNED (khác trả 409); bắt buộc có lý do; "
                    + "người đã được phân công cho chuyến nhận thông báo.")
    @PreAuthorize("hasRole('FLEET_COORDINATOR')")
    @PostMapping("/trips/{id}/cancel")
    public TripResponse cancelTrip(@PathVariable UUID id, @Valid @RequestBody CancelTripRequest request) {
        return tripService.cancelTrip(SecurityUtils.getCurrentUserId(), id, request);
    }
}
