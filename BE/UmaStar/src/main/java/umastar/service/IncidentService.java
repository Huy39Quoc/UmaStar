package umastar.service;

import umastar.dto.request.CreateIncidentRequest;
import umastar.dto.request.UpdateIncidentStatusRequest;
import umastar.dto.response.IncidentResponse;
import umastar.dto.response.PageResponse;
import umastar.enums.IncidentStatus;
import umastar.enums.IncidentType;
import umastar.enums.Role;
import umastar.enums.Severity;

import java.util.UUID;

/** Sự cố trên chuyến và xử lý khẩn cấp (Flow 5): Tài xế / Escort / Coordinator báo, Coordinator và Manager xử lý. */
public interface IncidentService {

    /**
     * Báo cáo sự cố. Người báo là Tài xế / Escort được phân công (TRIP_NOT_ASSIGNED_STAFF nếu không) hoặc Coordinator phụ trách đơn
     * (TRIP_NOT_ASSIGNED_COORDINATOR). Chuyến phải DEPARTED hoặc IN_TRANSIT (INCIDENT_TRIP_NOT_IN_PROGRESS).
     *
     * <p>Không nhận ROUTE_DEVIATION / UNEXPECTED_STOP (hệ thống tự phát hiện; INCIDENT_INVALID). HORSE_MEDICAL bắt buộc {@code horseId};
     * ngựa (nếu có) phải thuộc đơn (TRIP_HORSE_NOT_IN_ORDER). Tọa độ phải đi cùng nhau, bỏ trống thì lấy GPS cuối của chuyến; ảnh phải do
     * API upload ảnh sinh ra. Thành công: sự cố OPEN, thông báo Coordinator phụ trách và các Manager (HIGH/CRITICAL báo cả Customer).
     */
    IncidentResponse reportIncident(UUID userId, Role role, UUID tripId, CreateIncidentRequest request);

    /**
     * Danh sách sự cố, mới báo trước, lọc tùy chọn, phân trang. Manager thấy tất cả; Coordinator chỉ sự cố của đơn mình phụ trách;
     * Tài xế / Escort chỉ sự cố của chuyến được phân công.
     */
    PageResponse<IncidentResponse> listIncidents(UUID userId, Role role, IncidentStatus status, IncidentType type, Severity severity,
                                                 UUID tripId, UUID orderId, Integer page, Integer size, String sort);

    /** Chi tiết sự cố; quyền xem như {@link #listIncidents} (khác trả TRIP_NOT_ASSIGNED_COORDINATOR / TRIP_NOT_ASSIGNED_STAFF). */
    IncidentResponse getIncident(UUID userId, Role role, UUID incidentId);

    /**
     * Đổi trạng thái sự cố theo {@code OPEN → HANDLING → RESOLVED} (INCIDENT_INVALID_STATUS_TRANSITION nếu sai). Chỉ Manager hoặc
     * Coordinator phụ trách đơn. Đóng sự cố bắt buộc ghi chú xử lý (INCIDENT_RESOLUTION_REQUIRED) và ghi người/thời điểm đóng.
     * Thông báo người báo (nếu khác người xử lý); đóng sự cố HIGH/CRITICAL thông báo cả Customer.
     */
    IncidentResponse updateStatus(UUID userId, Role role, UUID incidentId, UpdateIncidentStatusRequest request);
}
