package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.response.OrderTrackingResponse;
import umastar.dto.response.TripTrackingResponse;
import umastar.security.SecurityUtils;
import umastar.service.TrackingService;

import java.time.Instant;
import java.util.UUID;

/** Theo dõi lộ trình và bản đồ GPS (Flow 4). Gốc {@code /api/v1} vì các API theo đơn và theo chuyến. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Tracking", description = "Theo dõi lộ trình & bản đồ GPS — [mọi vai trò liên quan]")
public class TrackingController {

    private static final String VIEWER_ROLES =
            "hasAnyRole('CUSTOMER', 'LOGISTICS_MANAGER', 'FLEET_COORDINATOR', 'TRANSPORT_SPECIALIST', 'DRIVER', 'ESCORT')";

    private final TrackingService trackingService;

    public TrackingController(TrackingService trackingService) {
        this.trackingService = trackingService;
    }

    /** Theo dõi cả đơn: trạng thái đơn và tình hình từng chuyến. */
    @Operation(summary = "[Mọi vai trò liên quan] Theo dõi lộ trình theo đơn",
            description = "Quyền truy cập: CUSTOMER chủ đơn (khác trả 404), LOGISTICS_MANAGER, TRANSPORT_SPECIALIST, FLEET_COORDINATOR phụ trách đơn (khác 403); "
                    + "DRIVER/ESCORT chỉ thấy các chuyến được phân công (không có chuyến nào trả 403). Trả từng chuyến theo thứ tự chặng, mỗi chuyến gồm: "
                    + "điểm dừng, nhật ký mốc, GPS cuối + lastLocationAt, hành trình đã đi (tối đa 2000 điểm mới nhất), sự cố đang mở (OPEN/HANDLING) "
                    + "và tóm tắt sức khỏe ngựa (bản ghi mới nhất của từng con).")
    @PreAuthorize(VIEWER_ROLES)
    @GetMapping("/orders/{id}/tracking")
    public OrderTrackingResponse getOrderTracking(@PathVariable UUID id) {
        return trackingService.getOrderTracking(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(), id);
    }

    /** Theo dõi một chuyến; {@code since} giúp client chỉ lấy thêm các điểm hành trình mới. */
    @Operation(summary = "[Mọi vai trò liên quan] Theo dõi lộ trình theo chuyến",
            description = "Quyền truy cập: CUSTOMER chủ đơn (khác trả 404), LOGISTICS_MANAGER, TRANSPORT_SPECIALIST, FLEET_COORDINATOR phụ trách đơn (khác 403), "
                    + "DRIVER/ESCORT được phân công (khác 403). Nội dung như theo dõi theo đơn nhưng cho một chuyến. "
                    + "since (ISO-8601, tùy chọn): chỉ trả các điểm hành trình từ thời điểm đó trở đi (cập nhật dần); bỏ trống thì trả tối đa 2000 điểm mới nhất "
                    + "và pathTruncated cho biết còn điểm cũ hơn.")
    @PreAuthorize(VIEWER_ROLES)
    @GetMapping("/trips/{id}/tracking")
    public TripTrackingResponse getTripTracking(@PathVariable UUID id,
                                                @RequestParam(required = false)
                                                @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant since) {
        return trackingService.getTripTracking(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(), id, since);
    }
}
