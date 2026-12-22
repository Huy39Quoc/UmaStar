package umastar.repository.projection;

import umastar.enums.OrderStatus;

/** Số đơn theo trạng thái (tổng quan). */
public record OrderStatusCount(OrderStatus status, Long count) {
}
