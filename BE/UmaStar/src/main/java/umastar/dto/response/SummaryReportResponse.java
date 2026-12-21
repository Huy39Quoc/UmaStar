package umastar.dto.response;

import umastar.enums.OrderStatus;
import umastar.enums.TripStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Tổng quan cho Manager: số đơn / chuyến theo trạng thái hiện tại (mọi trạng thái đều có mặt, giá trị 0 nếu không có), sự cố đang mở,
 * đề xuất đổi lộ trình chờ duyệt và kết quả 30 ngày gần nhất (kể cả hôm nay).
 */
public record SummaryReportResponse(
        Instant generatedAt,
        Map<OrderStatus, Long> ordersByStatus,
        Map<TripStatus, Long> tripsByStatus,
        long activeTrips,
        long openIncidents,
        long highSeverityOpenIncidents,
        long pendingRouteChanges,
        Last30Days last30Days) {

    /** Kết quả khoảng 30 ngày gần nhất: đơn hoàn tất, doanh thu theo loại tiền và tỷ lệ giao đúng hạn. */
    public record Last30Days(
            LocalDate from,
            LocalDate to,
            long completedOrders,
            List<RevenueReportResponse.CurrencyTotal> revenue,
            BigDecimal onTimeRatePercent) {
    }
}
