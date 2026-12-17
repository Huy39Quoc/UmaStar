package umastar.service;

import umastar.dto.request.CancelTripRequest;
import umastar.dto.request.CreateTripRequest;
import umastar.dto.response.TripResponse;

import java.util.UUID;

/** Nghiệp vụ lập kế hoạch chuyến vận chuyển (Flow 3), dành cho Fleet Coordinator được phân công đơn. */
public interface TripService {

    /**
     * Tạo chuyến cho đơn. Người gọi phải là Coordinator được phân công cho đơn (TRIP_NOT_ASSIGNED_COORDINATOR), đơn phải đang
     * APPROVED/DOC_PROCESSING/READY; phương tiện phải AVAILABLE, đủ sức chứa cho số ngựa của đơn và không trùng lịch với chuyến
     * đang hoạt động khác; thời gian bắt đầu không ở quá khứ và kết thúc sau bắt đầu. Số thứ tự chuyến trong đơn tự tăng.
     */
    TripResponse createTrip(UUID coordinatorId, UUID orderId, CreateTripRequest request);

    /**
     * Sửa chuyến (thay thế toàn bộ phương tiện, số hiệu chuyến bay và lịch dự kiến), chỉ khi chuyến còn PLANNED; áp lại mọi quy tắc
     * như khi tạo (không tính trùng lịch với chính nó). Sửa chuyến đã xác nhận sẽ hủy xác nhận để phải xác nhận lại.
     */
    TripResponse updateTrip(UUID coordinatorId, UUID tripId, CreateTripRequest request);

    /**
     * Xác nhận kế hoạch chuyến (chốt để tài xế/escort thực hiện). Chỉ chuyến PLANNED chưa xác nhận của đơn còn lập kế hoạch được
     * (TRIP_ALREADY_CONFIRMED nếu đã xác nhận). Kế hoạch phải đủ điều kiện (TRIP_NOT_CONFIRMABLE, thông báo liệt kê mọi điểm còn thiếu):
     * giờ xuất phát chưa ở quá khứ; phương tiện còn AVAILABLE; có điểm dừng ORIGIN và DESTINATION, đơn quốc tế có thêm CUSTOMS;
     * ít nhất một ESCORT, và ít nhất một DRIVER trừ khi phương tiện là AIR_STALL; mọi người được phân công vẫn ACTIVE.
     * Thành công thì đặt confirmed và confirmedAt, đồng thời thông báo cho những người được phân công.
     */
    TripResponse confirmTrip(UUID coordinatorId, UUID tripId);

    /** Hủy chuyến PLANNED kèm lý do; những người đã được phân công cho chuyến nhận thông báo. */
    TripResponse cancelTrip(UUID coordinatorId, UUID tripId, CancelTripRequest request);
}
