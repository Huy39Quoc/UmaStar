package umastar.service;

import umastar.dto.request.AdjustStopStatusRequest;
import umastar.dto.response.TripStatusLogResponse;

import java.util.UUID;

/**
 * Coordinator điều chỉnh thủ công trạng thái điểm dừng của chuyến đang chạy (sửa báo cáo sai hoặc quên của Tài xế / Escort,
 * đánh dấu điểm bị bỏ qua). Mỗi lần điều chỉnh ghi một nhật ký {@code manual=true} kèm lý do để truy vết.
 */
public interface TripStopStatusService {

    /**
     * Đổi trạng thái một điểm dừng. Chỉ Coordinator phụ trách đơn (TRIP_NOT_ASSIGNED_COORDINATOR); chuyến phải DEPARTED hoặc IN_TRANSIT
     * (TRIP_NOT_IN_PROGRESS); không điều chỉnh điểm ORIGIN (ghi nhận khi bắt đầu chuyến, TRIP_STOP_INVALID).
     *
     * <p>Các chuyển hợp lệ (TRIP_STOP_INVALID_TRANSITION nếu khác; TRIP_STATUS_LOG_DUPLICATE nếu trạng thái không đổi):
     * PENDING → ARRIVED/SKIPPED; ARRIVED → CLEARED/PENDING; CLEARED → ARRIVED; SKIPPED → PENDING/ARRIVED. CLEARED chỉ cho điểm CUSTOMS
     * (TRIP_STOP_INVALID). Giữ thứ tự lộ trình (TRIP_STOP_OUT_OF_ORDER): sang ARRIVED khi mọi điểm trước đã khác PENDING; về PENDING khi
     * mọi điểm sau đều đang PENDING. {@code occurredAt} (mặc định bây giờ) không ở tương lai quá 5 phút, không trước giờ xuất phát thực tế,
     * giờ đến không trước giờ đến điểm trước, giờ thông quan không trước giờ đến chính điểm đó (TRIP_STATUS_LOG_INVALID).
     *
     * <p>Thành công: cập nhật điểm dừng (ARRIVED ghi giờ đến; PENDING xóa giờ đến/đi), chuyến DEPARTED chuyển IN_TRANSIT khi sang ARRIVED/CLEARED,
     * và ghi nhật ký (ARRIVED_STOP, CUSTOMS_CLEARED, STOP_SKIPPED, STOP_REVERTED) với {@code manual=true} và lý do trong ghi chú.
     */
    TripStatusLogResponse adjustStopStatus(UUID coordinatorId, UUID tripId, UUID stopId, AdjustStopStatusRequest request);
}
