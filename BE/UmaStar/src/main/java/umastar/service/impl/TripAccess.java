package umastar.service.impl;

import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.User;
import umastar.enums.Role;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;

import java.util.UUID;

/** Quy tắc quyền xem dữ liệu theo chuyến / theo đơn dùng chung cho các API chỉ đọc (nhật ký sức khỏe ngựa, theo dõi lộ trình). */
final class TripAccess {

    private TripAccess() {
    }

    /**
     * Quyền xem một chuyến: Manager và Specialist xem mọi chuyến; Coordinator phải phụ trách đơn (TRIP_NOT_ASSIGNED_COORDINATOR);
     * Tài xế / Escort phải được phân công (TRIP_NOT_ASSIGNED_STAFF); Customer chỉ xem chuyến của đơn mình, khác báo
     * TRIP_NOT_FOUND để không lộ chuyến.
     */
    static void requireCanView(Trip trip, UUID userId, Role role) {
        switch (role) {
            case LOGISTICS_MANAGER, TRANSPORT_SPECIALIST -> {
                // xem được mọi chuyến
            }
            case FLEET_COORDINATOR -> TripServiceImpl.requireAssignedCoordinator(trip.getOrder(), userId);
            case DRIVER, ESCORT -> TripExecutionServiceImpl.requireAssignedStaff(trip, userId);
            case CUSTOMER -> {
                if (!isOrderOwner(trip.getOrder(), userId)) {
                    throw new AppException(ErrorCode.TRIP_NOT_FOUND);
                }
            }
        }
    }

    /**
     * Quyền xem một đơn: như {@link #requireCanView} nhưng Customer không phải chủ đơn báo ORDER_NOT_FOUND. Tài xế / Escort không
     * kiểm tra ở đây vì họ chỉ thấy các chuyến được phân công của đơn (lọc ở nơi gọi).
     */
    static void requireCanViewOrder(TransportOrder order, UUID userId, Role role) {
        switch (role) {
            case LOGISTICS_MANAGER, TRANSPORT_SPECIALIST, DRIVER, ESCORT -> {
                // Manager/Specialist xem mọi đơn; Tài xế/Escort được lọc theo chuyến
            }
            case FLEET_COORDINATOR -> TripServiceImpl.requireAssignedCoordinator(order, userId);
            case CUSTOMER -> {
                if (!isOrderOwner(order, userId)) {
                    throw new AppException(ErrorCode.ORDER_NOT_FOUND);
                }
            }
        }
    }

    /** Người dùng có phải tài khoản của khách hàng đặt đơn này không. */
    static boolean isOrderOwner(TransportOrder order, UUID userId) {
        User owner = order.getCustomer().getUser();
        return owner != null && owner.getId().equals(userId);
    }

    /** Người dùng có được phân công (mọi vai trò) trên chuyến này không. */
    static boolean isAssigned(Trip trip, UUID userId) {
        return trip.getAssignments().stream().anyMatch(a -> a.getUser().getId().equals(userId));
    }
}
