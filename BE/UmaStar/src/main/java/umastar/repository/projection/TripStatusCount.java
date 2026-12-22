package umastar.repository.projection;

import umastar.enums.TripStatus;

/** Số chuyến theo trạng thái (tổng quan). */
public record TripStatusCount(TripStatus status, Long count) {
}
