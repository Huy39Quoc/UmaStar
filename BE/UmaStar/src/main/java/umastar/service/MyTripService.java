package umastar.service;

import umastar.dto.response.MyTripDetailResponse;
import umastar.dto.response.MyTripSummaryResponse;
import umastar.dto.response.PageResponse;
import umastar.enums.TripStatus;

import java.util.UUID;

/**
 * Chuyến của tôi dành cho Tài xế / Escort: chỉ thấy các chuyến mình được phân công (kể cả chuyến chưa xác nhận, để thấy kế hoạch
 * sắp tới; cờ {@code confirmed} cho biết kế hoạch đã chốt chưa). Chuyến không thuộc về mình được coi như không tồn tại.
 */
public interface MyTripService {

    /** Danh sách chuyến được phân công, mới nhất trước (theo giờ xuất phát dự kiến); {@code status} null là mọi trạng thái. */
    PageResponse<MyTripSummaryResponse> getMyTrips(UUID userId, TripStatus status, Integer page, Integer size);

    /** Chi tiết một chuyến được phân công; chuyến không tồn tại hoặc không được phân công trả TRIP_NOT_FOUND (404). */
    MyTripDetailResponse getMyTrip(UUID userId, UUID tripId);
}
