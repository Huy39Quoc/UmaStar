package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.response.MyTripDetailResponse;
import umastar.dto.response.MyTripSummaryResponse;
import umastar.dto.response.PageResponse;
import umastar.enums.TripStatus;
import umastar.security.SecurityUtils;
import umastar.service.MyTripService;

import java.util.UUID;

/** Chuyến được phân công cho Tài xế / Escort (Flow 3 — phía thực hiện). Chỉ thấy chuyến của chính mình. */
@RestController
@RequestMapping("/api/v1/my/trips")
@Tag(name = "My Trips", description = "Chuyến của tôi — [DRIVER, ESCORT được phân công]")
public class MyTripController {

    private final MyTripService myTripService;

    public MyTripController(MyTripService myTripService) {
        this.myTripService = myTripService;
    }

    /** Danh sách chuyến tôi được phân công, mới nhất trước. */
    @Operation(summary = "[DRIVER, ESCORT] Danh sách chuyến được phân công",
            description = "Quyền truy cập: DRIVER, ESCORT; chỉ thấy chuyến mình được phân công (kể cả chuyến chưa xác nhận: xem cờ confirmed). "
                    + "Lọc tùy chọn theo status; sắp xếp theo giờ xuất phát dự kiến giảm dần; phân trang page/size. Trả vai trò của tôi và số ngựa của đơn.")
    @PreAuthorize("hasAnyRole('DRIVER', 'ESCORT')")
    @GetMapping
    public PageResponse<MyTripSummaryResponse> getMyTrips(@RequestParam(required = false) TripStatus status,
                                                          @RequestParam(required = false) Integer page,
                                                          @RequestParam(required = false) Integer size) {
        return myTripService.getMyTrips(SecurityUtils.getCurrentUserId(), status, page, size);
    }

    /** Chi tiết một chuyến tôi được phân công. */
    @Operation(summary = "[DRIVER, ESCORT] Chi tiết chuyến được phân công",
            description = "Quyền truy cập: DRIVER, ESCORT; chuyến không tồn tại hoặc không được phân công trả 404. Trả lịch trình, điểm dừng theo thứ tự, "
                    + "ngựa của đơn kèm số chuồng và ghi chú chăm sóc, cùng đồng đội được phân công.")
    @PreAuthorize("hasAnyRole('DRIVER', 'ESCORT')")
    @GetMapping("/{id}")
    public MyTripDetailResponse getMyTrip(@PathVariable UUID id) {
        return myTripService.getMyTrip(SecurityUtils.getCurrentUserId(), id);
    }
}
