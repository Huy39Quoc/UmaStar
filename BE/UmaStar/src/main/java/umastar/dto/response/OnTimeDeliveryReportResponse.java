package umastar.dto.response;

import umastar.enums.TransportType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Báo cáo giao đúng hạn (on-time delivery): các chuyến DELIVERED có giờ kết thúc thực tế trong khoảng ngày. Chuyến đúng hạn khi
 * {@code actualEnd ≤ plannedEnd + toleranceMinutes}; chuyến không có {@code plannedEnd} không xét ({@code deliveredTrips - scheduledTrips}).
 * {@code onTimeRatePercent} là {@code null} khi không có chuyến nào để xét; độ trễ tính theo phút so với {@code plannedEnd} (không trừ dung sai)
 * và chỉ trên các chuyến trễ.
 */
public record OnTimeDeliveryReportResponse(
        LocalDate from,
        LocalDate to,
        long toleranceMinutes,
        long deliveredTrips,
        long scheduledTrips,
        long onTimeTrips,
        long lateTrips,
        BigDecimal onTimeRatePercent,
        Long averageDelayMinutes,
        Long maxDelayMinutes,
        List<TransportTypeBreakdown> byTransportType) {

    public record TransportTypeBreakdown(
            TransportType transportType,
            long scheduledTrips,
            long onTimeTrips,
            long lateTrips,
            BigDecimal onTimeRatePercent) {
    }
}
