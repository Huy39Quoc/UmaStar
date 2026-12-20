package umastar.repository.projection;

import umastar.enums.TransportType;

import java.time.Instant;
import java.util.UUID;

/** Một chuyến đã giao cho báo cáo đúng hạn (on-time delivery). */
public record DeliveredTripRow(UUID tripId, TransportType transportType, Instant plannedEnd, Instant actualEnd) {
}
