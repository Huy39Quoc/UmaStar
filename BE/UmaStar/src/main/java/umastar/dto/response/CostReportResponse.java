package umastar.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Báo cáo chi phí: so sánh giá báo ({@code quotedPrice}) với chi phí thực tế ({@code actualCost}) và chi phí phát sinh đã duyệt
 * ({@code extraCost} của các yêu cầu đổi lộ trình APPROVED) của các đơn đã giao (DELIVERED / COMPLETED) trong khoảng ngày, tính theo
 * lần bàn giao muộn nhất của đơn. Gom theo loại tiền; chênh lệch ({@code variance = actual - quoted}) chỉ tính trên các đơn đã chốt
 * chi phí thực tế, còn chi phí phát sinh tính trên mọi đơn đã giao trong khoảng.
 */
public record CostReportResponse(
        LocalDate from,
        LocalDate to,
        List<CurrencySummary> summaries,
        List<Overrun> topOverruns) {

    public record CurrencySummary(
            String currency,
            long orderCount,
            long ordersWithActualCost,
            BigDecimal totalQuotedPrice,
            BigDecimal totalActualCost,
            BigDecimal variance,
            BigDecimal totalApprovedExtraCost) {
    }

    /** Tối đa 10 đơn vượt giá báo nhiều nhất ({@code variance > 0}). */
    public record Overrun(
            UUID orderId,
            String orderCode,
            String currency,
            BigDecimal quotedPrice,
            BigDecimal actualCost,
            BigDecimal variance,
            BigDecimal approvedExtraCost) {
    }
}
