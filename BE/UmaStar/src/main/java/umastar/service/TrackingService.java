package umastar.service;

import umastar.dto.response.OrderTrackingResponse;
import umastar.dto.response.TripTrackingResponse;
import umastar.enums.Role;

import java.time.Instant;
import java.util.UUID;

/** Theo dõi lộ trình và bản đồ GPS (Flow 4): chỉ đọc, gom dữ liệu của chuyến / đơn cho màn hình theo dõi. */
public interface TrackingService {

    /**
     * Theo dõi một chuyến. Quyền xem: Customer chủ đơn (khác trả TRIP_NOT_FOUND), Manager và Specialist, Coordinator phụ trách đơn
     * (TRIP_NOT_ASSIGNED_COORDINATOR), Tài xế / Escort được phân công (TRIP_NOT_ASSIGNED_STAFF).
     *
     * <p>{@code since} (tùy chọn) chỉ lấy các điểm hành trình từ thời điểm đó trở đi, để client cập nhật dần; bỏ trống thì lấy tối đa
     * 2000 điểm mới nhất (đặt {@code pathTruncated} khi chuyến có nhiều hơn).
     */
    TripTrackingResponse getTripTracking(UUID userId, Role role, UUID tripId, Instant since);

    /**
     * Theo dõi cả đơn: các chuyến theo thứ tự chặng. Customer không phải chủ đơn trả ORDER_NOT_FOUND; Coordinator phải phụ trách đơn.
     * Tài xế / Escort chỉ thấy các chuyến được phân công và nhận TRIP_NOT_ASSIGNED_STAFF nếu không có chuyến nào của đơn.
     */
    OrderTrackingResponse getOrderTracking(UUID userId, Role role, UUID orderId);
}
