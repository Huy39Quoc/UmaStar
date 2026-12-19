package umastar.service;

import umastar.dto.request.UpdateTripLocationRequest;
import umastar.dto.response.TripLocationResponse;

import java.util.UUID;

/**
 * Theo dõi vị trí GPS của chuyến đang chạy (Flow 4). Thiết bị của Tài xế / Escort gửi vị trí định kỳ; hệ thống giữ vị trí hiện tại,
 * lưu lịch sử di chuyển có chọn lọc và tự cảnh báo khi xe lệch tuyến hoặc dừng bất thường.
 */
public interface TripLocationService {

    /**
     * Ghi nhận vị trí hiện tại. Người gọi phải là Tài xế / Escort được phân công (TRIP_NOT_ASSIGNED_STAFF); chuyến phải DEPARTED hoặc
     * IN_TRANSIT (TRIP_NOT_IN_PROGRESS). Gửi dày hơn khoảng tối thiểu giữa hai lần cập nhật của chuyến bị từ chối (TOO_MANY_REQUESTS).
     *
     * <p>Thành công: cập nhật vị trí và giờ cập nhật cuối của chuyến; lưu điểm vào lịch sử khi chưa có điểm nào, đã di chuyển đủ xa
     * hoặc đã đủ lâu kể từ điểm lưu trước. Với chuyến không đi bằng AIR_STALL, tự tạo sự cố ROUTE_DEVIATION (xe cách đường nối
     * các điểm dừng quá ngưỡng) hoặc UNEXPECTED_STOP (xe đứng yên quá lâu ngoài các điểm dừng) rồi thông báo Coordinator phụ trách đơn
     * và các Manager; không phát lại khi cảnh báo cùng loại còn chưa xử lý hoặc vừa phát trong thời gian chờ.
     */
    TripLocationResponse updateLocation(UUID userId, UUID tripId, UpdateTripLocationRequest request);
}
