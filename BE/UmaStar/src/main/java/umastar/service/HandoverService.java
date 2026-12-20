package umastar.service;

import umastar.dto.request.ConfirmHandoverRequest;
import umastar.dto.request.CreateHandoverRequest;
import umastar.dto.response.HandoverResponse;
import umastar.enums.Role;

import java.util.UUID;

/** Bàn giao & nghiệm thu (Flow 6): Tài xế / Escort lập biên bản, Customer xác nhận và đánh giá. */
public interface HandoverService {

    /**
     * Lập biên bản bàn giao khi chuyến đã đến điểm đích. Người lập là Tài xế / Escort được phân công (TRIP_NOT_ASSIGNED_STAFF);
     * mỗi chuyến một biên bản (HANDOVER_ALREADY_EXISTS); chuyến phải IN_TRANSIT (TRIP_INVALID_STATUS_TRANSITION) và điểm DESTINATION
     * đã ARRIVED (HANDOVER_DESTINATION_NOT_ARRIVED); chữ ký và ảnh phải do API upload của hệ thống sinh ra (HANDOVER_INVALID).
     *
     * <p>Trong một giao dịch: chuyến DELIVERED + {@code actualEnd}, xe trả AVAILABLE, ghi mốc DELIVERED vào nhật ký chuyến. Khi mọi
     * chuyến (trừ chuyến đã hủy) của đơn đều DELIVERED thì đơn chuyển DELIVERED và thông báo Customer. Coordinator luôn được báo.
     */
    HandoverResponse createHandover(UUID userId, UUID tripId, CreateHandoverRequest request);

    /**
     * Xem biên bản bàn giao của chuyến (HANDOVER_NOT_FOUND nếu chưa có). Quyền xem như các API theo chuyến khác: Customer chủ đơn
     * (khác trả TRIP_NOT_FOUND), Manager, Specialist, Coordinator phụ trách đơn, Tài xế / Escort được phân công.
     */
    HandoverResponse getHandoverByTrip(UUID userId, Role role, UUID tripId);

    /**
     * Customer chủ đơn xác nhận biên bản (khác trả HANDOVER_NOT_FOUND để không lộ biên bản); chỉ xác nhận một lần
     * (HANDOVER_ALREADY_CONFIRMED). Ghi {@code confirmedAt}, đánh giá tùy chọn. Đơn chuyển COMPLETED khi đơn đang DELIVERED và mọi
     * biên bản của đơn đã được xác nhận. Thông báo Coordinator phụ trách.
     */
    HandoverResponse confirmHandover(UUID userId, UUID handoverId, ConfirmHandoverRequest request);
}
