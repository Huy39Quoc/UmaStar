package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.request.CancelTripRequest;
import umastar.dto.request.CreateTripAssignmentRequest;
import umastar.dto.request.CreateTripRequest;
import umastar.dto.request.ReorderStopsRequest;
import umastar.dto.request.TripStopRequest;
import umastar.dto.response.TripAssignmentResponse;
import umastar.dto.response.TripResponse;
import umastar.dto.response.TripStopResponse;
import umastar.security.SecurityUtils;
import umastar.service.TripAssignmentService;
import umastar.service.TripService;
import umastar.service.TripStopService;

import java.util.List;
import java.util.UUID;

/** API lập kế hoạch chuyến vận chuyển (Flow 3). Gốc {@code /api/v1} vì có cả API theo đơn ({@code /orders/{orderId}/trips}) lẫn theo chuyến ({@code /trips/{id}}). */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Trips", description = "Lập kế hoạch chuyến — [FLEET_COORDINATOR được phân công đơn]")
public class TripController {

    private final TripService tripService;
    private final TripStopService tripStopService;
    private final TripAssignmentService tripAssignmentService;

    public TripController(TripService tripService, TripStopService tripStopService, TripAssignmentService tripAssignmentService) {
        this.tripService = tripService;
        this.tripStopService = tripStopService;
        this.tripAssignmentService = tripAssignmentService;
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

    /** Xác nhận kế hoạch chuyến khi đã đủ điểm dừng và nhân sự. */
    @Operation(summary = "[FLEET_COORDINATOR] Xác nhận kế hoạch chuyến",
            description = "Quyền truy cập: Chỉ FLEET_COORDINATOR được phân công cho đơn của chuyến. Chỉ chuyến PLANNED chưa xác nhận (đã xác nhận trả 409). "
                    + "Điều kiện (thiếu thì trả 409 kèm mọi điểm còn thiếu): giờ xuất phát chưa ở quá khứ; phương tiện AVAILABLE; có điểm dừng ORIGIN và DESTINATION, "
                    + "đơn quốc tế có CUSTOMS; ít nhất một ESCORT và một DRIVER (trừ xe AIR_STALL); mọi người được phân công còn ACTIVE. "
                    + "Thành công: confirmed=true, confirmedAt, và người được phân công nhận thông báo.")
    @PreAuthorize("hasRole('FLEET_COORDINATOR')")
    @PostMapping("/trips/{id}/confirm")
    public TripResponse confirmTrip(@PathVariable UUID id) {
        return tripService.confirmTrip(SecurityUtils.getCurrentUserId(), id);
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

    /** Thêm điểm dừng; trả về toàn bộ danh sách điểm dừng của chuyến sau khi thêm. */
    @Operation(summary = "[FLEET_COORDINATOR] Thêm điểm dừng",
            description = "Quyền truy cập: Chỉ FLEET_COORDINATOR được phân công cho đơn, chỉ chuyến PLANNED. sequenceNo (tùy chọn) là vị trí chèn; không gửi thì "
                    + "ORIGIN vào đầu, DESTINATION vào cuối, loại khác vào cuối (hoặc ngay trước DESTINATION). ORIGIN chỉ một điểm và ở đầu, DESTINATION chỉ một "
                    + "điểm và ở cuối; plannedArrival nằm trong khoảng chuyến và tăng dần; OTHER bắt buộc customTypeName; latitude/longitude gửi cùng nhau. "
                    + "Trả về toàn bộ danh sách điểm dừng (sequenceNo liên tục từ 1).")
    @PreAuthorize("hasRole('FLEET_COORDINATOR')")
    @PostMapping("/trips/{id}/stops")
    @ResponseStatus(HttpStatus.CREATED)
    public List<TripStopResponse> addStop(@PathVariable UUID id, @Valid @RequestBody TripStopRequest request) {
        return tripStopService.addStop(SecurityUtils.getCurrentUserId(), id, request);
    }

    /** Sửa nội dung một điểm dừng (thay thế toàn bộ; vị trí đổi bằng reorder). */
    @Operation(summary = "[FLEET_COORDINATOR] Sửa điểm dừng",
            description = "Quyền truy cập: Chỉ FLEET_COORDINATOR được phân công cho đơn, chỉ chuyến PLANNED. Thay thế toàn bộ nội dung điểm dừng và áp lại mọi quy tắc; "
                    + "sequenceNo trong body bị bỏ qua (dùng PATCH .../stops/reorder để đổi vị trí). Trả về toàn bộ danh sách điểm dừng.")
    @PreAuthorize("hasRole('FLEET_COORDINATOR')")
    @PutMapping("/trips/{id}/stops/{stopId}")
    public List<TripStopResponse> updateStop(@PathVariable UUID id, @PathVariable UUID stopId, @Valid @RequestBody TripStopRequest request) {
        return tripStopService.updateStop(SecurityUtils.getCurrentUserId(), id, stopId, request);
    }

    /** Xóa một điểm dừng; các điểm còn lại được đánh số lại liên tục từ 1. */
    @Operation(summary = "[FLEET_COORDINATOR] Xóa điểm dừng",
            description = "Quyền truy cập: Chỉ FLEET_COORDINATOR được phân công cho đơn, chỉ chuyến PLANNED. Các điểm còn lại được đánh số lại liên tục từ 1; "
                    + "trả về danh sách điểm dừng còn lại.")
    @PreAuthorize("hasRole('FLEET_COORDINATOR')")
    @DeleteMapping("/trips/{id}/stops/{stopId}")
    public List<TripStopResponse> deleteStop(@PathVariable UUID id, @PathVariable UUID stopId) {
        return tripStopService.deleteStop(SecurityUtils.getCurrentUserId(), id, stopId);
    }

    /** Sắp xếp lại thứ tự điểm dừng. */
    @Operation(summary = "[FLEET_COORDINATOR] Sắp xếp lại điểm dừng",
            description = "Quyền truy cập: Chỉ FLEET_COORDINATOR được phân công cho đơn, chỉ chuyến PLANNED. stopIds phải liệt kê đúng một lần mọi điểm dừng theo "
                    + "thứ tự mới, mỗi phần tử có thể kèm plannedArrival/plannedDeparture mới (bỏ trống thì giữ giờ cũ); thứ tự mới vẫn phải thỏa ORIGIN ở đầu, "
                    + "DESTINATION ở cuối và giờ đến tăng dần. Trả về danh sách điểm dừng theo thứ tự mới.")
    @PreAuthorize("hasRole('FLEET_COORDINATOR')")
    @PatchMapping("/trips/{id}/stops/reorder")
    public List<TripStopResponse> reorderStops(@PathVariable UUID id, @Valid @RequestBody ReorderStopsRequest request) {
        return tripStopService.reorderStops(SecurityUtils.getCurrentUserId(), id, request);
    }

    /** Phân công Tài xế hoặc Escort vào chuyến; trả về toàn bộ danh sách phân công của chuyến sau khi thêm. */
    @Operation(summary = "[FLEET_COORDINATOR] Phân công Tài xế / Escort",
            description = "Quyền truy cập: Chỉ FLEET_COORDINATOR được phân công cho đơn, chỉ chuyến PLANNED (khác trả 409). userId phải là tài khoản ACTIVE có role "
                    + "trùng assignmentRole (DRIVER hoặc ESCORT; sai trả 400), chưa được phân công đúng vai trò đó trên chuyến (trả 409) và không có chuyến "
                    + "PLANNED/DEPARTED/IN_TRANSIT khác trùng thời gian, kể cả chạm mốc (trả 409). Thay đổi nhân sự hủy trạng thái đã xác nhận của chuyến. "
                    + "Trả về toàn bộ danh sách phân công (tài xế trước, escort sau).")
    @PreAuthorize("hasRole('FLEET_COORDINATOR')")
    @PostMapping("/trips/{id}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public List<TripAssignmentResponse> addAssignment(@PathVariable UUID id, @Valid @RequestBody CreateTripAssignmentRequest request) {
        return tripAssignmentService.addAssignment(SecurityUtils.getCurrentUserId(), id, request);
    }

    /** Gỡ một phân công khỏi chuyến; trả về danh sách phân công còn lại. */
    @Operation(summary = "[FLEET_COORDINATOR] Gỡ phân công Tài xế / Escort",
            description = "Quyền truy cập: Chỉ FLEET_COORDINATOR được phân công cho đơn, chỉ chuyến PLANNED (khác trả 409). Phân công không thuộc chuyến trả 404. "
                    + "Gỡ nhân sự hủy trạng thái đã xác nhận của chuyến; nếu chuyến đang được xác nhận, người bị gỡ nhận thông báo. Trả về danh sách phân công còn lại.")
    @PreAuthorize("hasRole('FLEET_COORDINATOR')")
    @DeleteMapping("/trips/{id}/assignments/{assignmentId}")
    public List<TripAssignmentResponse> deleteAssignment(@PathVariable UUID id, @PathVariable UUID assignmentId) {
        return tripAssignmentService.deleteAssignment(SecurityUtils.getCurrentUserId(), id, assignmentId);
    }
}
