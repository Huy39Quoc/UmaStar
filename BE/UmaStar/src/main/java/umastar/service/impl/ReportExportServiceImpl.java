package umastar.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.config.ReportProperties;
import umastar.dto.response.CostReportResponse;
import umastar.dto.response.OnTimeDeliveryReportResponse;
import umastar.dto.response.RevenueReportResponse;
import umastar.dto.response.SummaryReportResponse;
import umastar.service.ReportExportService;
import umastar.service.ReportService;
import umastar.util.CsvWriter;

import java.time.LocalDate;

@Service
public class ReportExportServiceImpl implements ReportExportService {

    private static final String CSV_TYPE = "text/csv; charset=UTF-8";

    private final ReportService reportService;
    private final ReportProperties properties;

    public ReportExportServiceImpl(ReportService reportService, ReportProperties properties) {
        this.reportService = reportService;
        this.properties = properties;
    }

    @Override
    @Transactional(readOnly = true)
    public ExportedFile exportRevenue(LocalDate from, LocalDate to, String groupBy) {
        RevenueReportResponse report = reportService.getRevenue(from, to, groupBy);
        CsvWriter csv = new CsvWriter().row("Gom theo", "Mã nhóm", "Tên nhóm", "Loại tiền", "Số đơn", "Doanh thu");
        for (RevenueReportResponse.Group g : report.groups()) {
            csv.row(report.groupBy(), g.key(), g.label(), g.currency(), g.orderCount(), g.totalRevenue());
        }
        for (RevenueReportResponse.CurrencyTotal t : report.totals()) {
            csv.row("TỔNG", null, "Tổng cộng", t.currency(), t.orderCount(), t.totalRevenue());
        }
        return file("revenue_" + from + "_" + to, csv);
    }

    @Override
    @Transactional(readOnly = true)
    public ExportedFile exportCosts(LocalDate from, LocalDate to) {
        CostReportResponse report = reportService.getCosts(from, to);
        CsvWriter csv = new CsvWriter().row("Loại tiền", "Số đơn đã giao", "Số đơn đã chốt chi phí", "Tổng giá báo (đơn đã chốt)",
                "Tổng chi phí thực tế", "Chênh lệch (thực tế - giá báo)", "Tổng chi phí phát sinh đã duyệt");
        for (CostReportResponse.CurrencySummary s : report.summaries()) {
            csv.row(s.currency(), s.orderCount(), s.ordersWithActualCost(), s.totalQuotedPrice(), s.totalActualCost(),
                    s.variance(), s.totalApprovedExtraCost());
        }
        csv.blankLine().row("Mã đơn vượt giá báo", "Loại tiền", "Giá báo", "Chi phí thực tế", "Chênh lệch", "Chi phí phát sinh đã duyệt");
        for (CostReportResponse.Overrun o : report.topOverruns()) {
            csv.row(o.orderCode(), o.currency(), o.quotedPrice(), o.actualCost(), o.variance(), o.approvedExtraCost());
        }
        return file("costs_" + from + "_" + to, csv);
    }

    @Override
    @Transactional(readOnly = true)
    public ExportedFile exportOnTimeDelivery(LocalDate from, LocalDate to) {
        OnTimeDeliveryReportResponse r = reportService.getOnTimeDelivery(from, to);
        CsvWriter csv = new CsvWriter().row("Phạm vi", "Số chuyến đã giao", "Số chuyến có lịch", "Đúng hạn", "Trễ",
                "Tỷ lệ đúng hạn (%)", "Trễ trung bình (phút)", "Trễ lớn nhất (phút)", "Dung sai (phút)");
        csv.row("Tất cả", r.deliveredTrips(), r.scheduledTrips(), r.onTimeTrips(), r.lateTrips(), r.onTimeRatePercent(),
                r.averageDelayMinutes(), r.maxDelayMinutes(), r.toleranceMinutes());
        for (OnTimeDeliveryReportResponse.TransportTypeBreakdown b : r.byTransportType()) {
            csv.row(b.transportType(), null, b.scheduledTrips(), b.onTimeTrips(), b.lateTrips(), b.onTimeRatePercent(), null, null, null);
        }
        return file("on-time-delivery_" + from + "_" + to, csv);
    }

    @Override
    @Transactional(readOnly = true)
    public ExportedFile exportSummary() {
        SummaryReportResponse s = reportService.getSummary();
        CsvWriter csv = new CsvWriter().row("Chỉ số", "Giá trị");
        csv.row("Thời điểm lập báo cáo", s.generatedAt());
        s.ordersByStatus().forEach((status, count) -> csv.row("Đơn - " + status, count));
        s.tripsByStatus().forEach((status, count) -> csv.row("Chuyến - " + status, count));
        csv.row("Chuyến đang chạy", s.activeTrips());
        csv.row("Sự cố đang mở", s.openIncidents());
        csv.row("Sự cố HIGH/CRITICAL đang mở", s.highSeverityOpenIncidents());
        csv.row("Đề xuất đổi lộ trình chờ duyệt", s.pendingRouteChanges());
        SummaryReportResponse.Last30Days l = s.last30Days();
        csv.row("30 ngày gần nhất - từ ngày", l.from());
        csv.row("30 ngày gần nhất - đến ngày", l.to());
        csv.row("30 ngày gần nhất - đơn hoàn tất", l.completedOrders());
        for (RevenueReportResponse.CurrencyTotal t : l.revenue()) {
            csv.row("30 ngày gần nhất - doanh thu " + t.currency(), t.totalRevenue());
        }
        csv.row("30 ngày gần nhất - tỷ lệ giao đúng hạn (%)", l.onTimeRatePercent());
        return file("summary_" + LocalDate.ofInstant(s.generatedAt(), properties.zoneId()), csv);
    }

    private static ExportedFile file(String baseName, CsvWriter csv) {
        return new ExportedFile(baseName + ".csv", CSV_TYPE, csv.toBytes());
    }
}
