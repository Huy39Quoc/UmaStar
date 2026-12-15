package umastar.service;

import umastar.dto.request.ReorderStopsRequest;
import umastar.dto.request.TripStopRequest;
import umastar.dto.response.TripStopResponse;

import java.util.List;
import java.util.UUID;

/**
 * Quản lý điểm dừng của chuyến (Flow 3). Chỉ Coordinator được phân công cho đơn của chuyến, và chỉ khi chuyến còn PLANNED.
 * Mọi phương thức trả về toàn bộ danh sách điểm dừng sau thay đổi, theo thứ tự {@code sequenceNo} (luôn liên tục từ 1).
 * Mỗi lần thay đổi đảm bảo: ORIGIN (nếu có) ở đầu và DESTINATION (nếu có) ở cuối, mỗi loại tối đa một điểm; giờ đến dự kiến tăng
 * dần và nằm trong khoảng của chuyến; OTHER có tên loại; tọa độ hợp lệ. Việc chuyến đã đủ ORIGIN/DESTINATION và (đơn quốc tế)
 * có CUSTOMS được kiểm tra khi xác nhận kế hoạch chuyến.
 */
public interface TripStopService {

    List<TripStopResponse> addStop(UUID coordinatorId, UUID tripId, TripStopRequest request);

    List<TripStopResponse> updateStop(UUID coordinatorId, UUID tripId, UUID stopId, TripStopRequest request);

    List<TripStopResponse> deleteStop(UUID coordinatorId, UUID tripId, UUID stopId);

    /** Sắp xếp lại điểm dừng; kèm giờ mới khi cần để giờ đến vẫn tăng dần theo thứ tự mới. */
    List<TripStopResponse> reorderStops(UUID coordinatorId, UUID tripId, ReorderStopsRequest request);
}
