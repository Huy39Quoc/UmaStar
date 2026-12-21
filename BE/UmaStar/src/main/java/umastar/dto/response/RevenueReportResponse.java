package umastar.dto.response;

import umastar.enums.ReportGroupBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Báo cáo doanh thu: tổng {@code quotedPrice} của các đơn COMPLETED hoàn tất trong khoảng ngày (tính theo lần khách xác nhận bàn giao
 * muộn nhất của đơn), gom theo {@code groupBy} và theo loại tiền ({@code currency}). Các loại tiền khác nhau không bao giờ bị cộng chung.
 * Đơn chưa có {@code quotedPrice} vẫn được đếm vào {@code orderCount} nhưng đóng góp 0 vào doanh thu.
 */
public record RevenueReportResponse(
        LocalDate from,
        LocalDate to,
        ReportGroupBy groupBy,
        List<Group> groups,
        List<CurrencyTotal> totals) {

    /** Một nhóm: tháng ({@code yyyy-MM}), khách hàng (mã + tên) hoặc loại vận chuyển, trong một loại tiền. */
    public record Group(String key, String label, String currency, long orderCount, BigDecimal totalRevenue) {
    }

    /** Tổng của toàn báo cáo theo từng loại tiền. */
    public record CurrencyTotal(String currency, long orderCount, BigDecimal totalRevenue) {
    }
}
