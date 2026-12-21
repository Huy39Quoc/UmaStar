package umastar.service;

import umastar.dto.request.CreateTripStatusLogRequest;
import umastar.dto.response.TripResponse;
import umastar.dto.response.TripStatusLogResponse;
import umastar.enums.Role;

import java.util.UUID;

/**
 * Thực hiện chuyến trên đường (Flow 4): thao tác của Tài xế / Escort được phân công làm chuyến đổi trạng thái theo
 * {@link umastar.statemachine.TripStateMachine}.
 */
public interface TripExecutionService {

    /**
     * Bắt đầu chuyến. Người gọi phải là Tài xế / Escort được phân công trên chuyến (TRIP_NOT_ASSIGNED_STAFF nếu không). Chuyến phải
     * PLANNED (TRIP_INVALID_STATUS_TRANSITION) và đã xác nhận kế hoạch (TRIP_NOT_CONFIRMED); đơn phải READY hoặc đã IN_TRANSIT do chuyến
     * khác của cùng đơn đã xuất phát (TRIP_ORDER_NOT_READY); phương tiện phải AVAILABLE (TRIP_VEHICLE_UNAVAILABLE).
     *
     * <p>Thành công: chuyến DEPARTED với {@code actualStart}, phương tiện IN_USE, đơn READY chuyển IN_TRANSIT, điểm dừng ORIGIN ghi giờ
     * rời đi, thêm nhật ký mốc DEPARTED, và thông báo cho Coordinator phụ trách đơn cùng Customer của đơn.
     */
    TripResponse startTrip(UUID userId, UUID tripId);

    /**
     * Báo cáo một mốc lộ trình (đến điểm dừng, thông quan). Người báo là Tài xế / Escort được phân công (TRIP_NOT_ASSIGNED_STAFF nếu
     * không), hoặc Coordinator phụ trách đơn nhập thay ({@code role} = FLEET_COORDINATOR, ghi {@code manual=true}; TRIP_NOT_ASSIGNED_COORDINATOR
     * nếu không phụ trách đơn). Chuyến phải DEPARTED hoặc IN_TRANSIT (TRIP_NOT_IN_PROGRESS).
     *
     * <p>Chỉ nhận ARRIVED_STOP và CUSTOMS_CLEARED (TRIP_STATUS_LOG_INVALID với DEPARTED/DELIVERED: hai mốc này do bắt đầu chuyến và bàn giao
     * ghi). ARRIVED_STOP chỉ báo được cho điểm dừng còn PENDING và khi mọi điểm dừng trước đó đã được báo (TRIP_STOP_OUT_OF_ORDER);
     * CUSTOMS_CLEARED chỉ tại điểm dừng CUSTOMS đã ARRIVED. Báo lại mốc đã có trả TRIP_STATUS_LOG_DUPLICATE. {@code reportedAt} (mặc định
     * là bây giờ) không được ở tương lai quá 5 phút, không quá 24 giờ trước, không trước giờ xuất phát thực tế hay giờ đến điểm dừng.
     * Tọa độ phải đi cùng nhau.
     *
     * <p>Thành công: cập nhật điểm dừng (ARRIVED + giờ đến, hoặc CLEARED), chuyến DEPARTED chuyển IN_TRANSIT, và ghi nhật ký.
     */
    TripStatusLogResponse reportStatusLog(UUID userId, Role role, UUID tripId, CreateTripStatusLogRequest request);
}
