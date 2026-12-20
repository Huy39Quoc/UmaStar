package umastar.service;

import umastar.dto.request.CreateRouteChangeRequest;
import umastar.dto.request.DecideRouteChangeRequest;
import umastar.dto.response.PageResponse;
import umastar.dto.response.RouteChangeResponse;
import umastar.enums.ChangeRequestStatus;
import umastar.enums.Role;

import java.util.UUID;

/** Đổi lộ trình khẩn cấp (Flow 5): Coordinator đề xuất từ sự cố, Manager duyệt hoặc từ chối. */
public interface RouteChangeService {

    /**
     * Đề xuất đổi lộ trình cho một sự cố. Chỉ Coordinator phụ trách đơn (TRIP_NOT_ASSIGNED_COORDINATOR); sự cố chưa RESOLVED
     * (ROUTE_CHANGE_INCIDENT_CLOSED); chuyến đang DEPARTED/IN_TRANSIT (TRIP_NOT_IN_PROGRESS); {@code newEta} ở tương lai
     * (ROUTE_CHANGE_INVALID); mỗi chuyến tối đa một yêu cầu PENDING (ROUTE_CHANGE_ALREADY_PENDING). Lộ trình hiện tại được chụp vào
     * {@code oldRouteSummary}. Thành công: yêu cầu PENDING và thông báo các Manager.
     */
    RouteChangeResponse proposeRouteChange(UUID userId, UUID incidentId, CreateRouteChangeRequest request);

    /**
     * Manager duyệt yêu cầu PENDING (ROUTE_CHANGE_NOT_PENDING nếu đã xử lý). Trong một giao dịch: {@code plannedEnd} của chuyến và giờ
     * đến dự kiến của điểm DESTINATION chuyển thành {@code newEta}, yêu cầu thành APPROVED (giữ {@code extraCost} làm chi phí phát sinh
     * đã duyệt). Chuyến phải còn đang chạy và {@code newEta} chưa qua (ROUTE_CHANGE_INVALID). Thông báo Coordinator đề xuất, Customer
     * và Tài xế / Escort của chuyến.
     */
    RouteChangeResponse approve(UUID userId, UUID routeChangeId, DecideRouteChangeRequest request);

    /** Manager từ chối yêu cầu PENDING; {@code decisionNote} bắt buộc (ROUTE_CHANGE_DECISION_NOTE_REQUIRED). Thông báo Coordinator đề xuất. */
    RouteChangeResponse reject(UUID userId, UUID routeChangeId, DecideRouteChangeRequest request);

    /** Danh sách yêu cầu đổi lộ trình, mới nhất trước: Manager thấy tất cả, Coordinator chỉ yêu cầu thuộc đơn mình phụ trách. */
    PageResponse<RouteChangeResponse> listRouteChanges(UUID userId, Role role, ChangeRequestStatus status, UUID tripId,
                                                       UUID incidentId, Integer page, Integer size, String sort);
}
