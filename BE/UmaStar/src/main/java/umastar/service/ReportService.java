package umastar.service;

import umastar.dto.response.CostReportResponse;
import umastar.dto.response.OnTimeDeliveryReportResponse;
import umastar.dto.response.RevenueReportResponse;
import umastar.dto.response.SummaryReportResponse;

import java.time.LocalDate;

/** Báo cáo quản lý (Flow 7): doanh thu, chi phí, giao đúng hạn và tổng quan, chỉ đọc. */
public interface ReportService {

    /**
     * Doanh thu: tổng {@code quotedPrice} đơn COMPLETED hoàn tất trong {@code [from, to]}, gom theo {@code groupBy}
     * ({@code month} mặc định, {@code customer}, {@code transportType}) và theo loại tiền. {@code from ≤ to}, tối đa 366 ngày
     * (REPORT_INVALID_RANGE); {@code groupBy} sai (REPORT_INVALID_GROUP_BY).
     */
    RevenueReportResponse getRevenue(LocalDate from, LocalDate to, String groupBy);

    /** Chi phí thực tế so với giá báo và chi phí phát sinh đã duyệt của đơn đã giao trong {@code [from, to]} (cùng ràng buộc khoảng ngày). */
    CostReportResponse getCosts(LocalDate from, LocalDate to);

    /** Tỷ lệ giao đúng hạn của các chuyến DELIVERED kết thúc trong {@code [from, to]} (cùng ràng buộc khoảng ngày). */
    OnTimeDeliveryReportResponse getOnTimeDelivery(LocalDate from, LocalDate to);

    /** Tổng quan hiện tại cho dashboard Manager. */
    SummaryReportResponse getSummary();
}
