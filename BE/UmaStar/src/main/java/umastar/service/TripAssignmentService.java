package umastar.service;

import umastar.dto.request.CreateTripAssignmentRequest;
import umastar.dto.response.TripAssignmentResponse;

import java.util.List;
import java.util.UUID;

/**
 * Phân công Tài xế ({@code DRIVER}) và nhân viên đi kèm ({@code ESCORT}) cho chuyến (Flow 3). Chỉ Coordinator được phân công cho
 * đơn của chuyến, và chỉ khi chuyến còn PLANNED. Mọi phương thức trả về toàn bộ danh sách phân công của chuyến sau thay đổi
 * (tài xế trước, rồi escort, theo thời điểm phân công).
 *
 * <p>Thay đổi nhân sự làm chuyến mất trạng thái đã xác nhận để Coordinator xác nhận lại (việc kiểm tra đủ nhân sự tối thiểu
 * và thông báo cho người được phân công thuộc bước xác nhận kế hoạch chuyến).
 */
public interface TripAssignmentService {

    /**
     * Phân công một người vào chuyến. Người được chọn phải tồn tại, đang ACTIVE và có tài khoản đúng vai trò phân công
     * ({@code DRIVER} ↔ {@code DRIVER}, {@code ESCORT} ↔ {@code ESCORT}); chưa được phân công đúng vai trò đó trên chuyến này;
     * và không có chuyến PLANNED/DEPARTED/IN_TRANSIT khác trùng thời gian (kể cả chạm mốc).
     */
    List<TripAssignmentResponse> addAssignment(UUID coordinatorId, UUID tripId, CreateTripAssignmentRequest request);

    /**
     * Gỡ một phân công khỏi chuyến. Nếu chuyến đã được xác nhận (người đó đã nhận thông báo) thì người bị gỡ được thông báo
     * không còn phải đi chuyến này.
     */
    List<TripAssignmentResponse> deleteAssignment(UUID coordinatorId, UUID tripId, UUID assignmentId);
}
