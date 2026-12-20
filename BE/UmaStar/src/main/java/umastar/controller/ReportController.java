package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.response.CostReportResponse;
import umastar.dto.response.OnTimeDeliveryReportResponse;
import umastar.dto.response.RevenueReportResponse;
import umastar.dto.response.SummaryReportResponse;
import umastar.service.ReportService;

import java.time.LocalDate;

/** Báo cáo quản lý (Flow 7): chỉ Logistics Manager xem. */
@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports", description = "Báo cáo quản lý — [LOGISTICS_MANAGER]")
@PreAuthorize("hasRole('LOGISTICS_MANAGER')")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /** Doanh thu của các đơn đã hoàn tất trong khoảng ngày. */
    @Operation(summary = "[LOGISTICS_MANAGER] Báo cáo doanh thu",
            description = "Tổng quotedPrice của đơn COMPLETED hoàn tất trong [from, to] (tính theo lần khách xác nhận bàn giao muộn nhất), gom theo groupBy "
                    + "(month mặc định | customer | transportType) và theo loại tiền, không bao giờ cộng chung các loại tiền. "
                    + "from, to dạng yyyy-MM-dd; from ≤ to và tối đa 366 ngày (400); groupBy sai (400).")
    @GetMapping("/revenue")
    public RevenueReportResponse getRevenue(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                            @RequestParam(required = false) String groupBy) {
        return reportService.getRevenue(from, to, groupBy);
    }

    /** Chi phí thực tế so với giá báo và chi phí phát sinh đã duyệt. */
    @Operation(summary = "[LOGISTICS_MANAGER] Báo cáo chi phí",
            description = "Các đơn đã giao (DELIVERED/COMPLETED) trong [from, to] theo lần bàn giao muộn nhất: tổng giá báo, chi phí thực tế, chênh lệch (actual - quoted, "
                    + "chỉ trên đơn đã chốt chi phí) và tổng chi phí phát sinh từ các yêu cầu đổi lộ trình APPROVED, gom theo loại tiền; kèm tối đa 10 đơn vượt giá báo nhiều nhất. "
                    + "from ≤ to và tối đa 366 ngày (400).")
    @GetMapping("/costs")
    public CostReportResponse getCosts(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.getCosts(from, to);
    }

    /** Tỷ lệ giao đúng hạn. */
    @Operation(summary = "[LOGISTICS_MANAGER] Báo cáo giao đúng hạn (on-time delivery)",
            description = "Các chuyến DELIVERED kết thúc trong [from, to]: đúng hạn khi actualEnd ≤ plannedEnd + dung sai (app.report.on-time-tolerance-minutes, mặc định 30 phút). "
                    + "Trả tỷ lệ %, độ trễ trung bình / lớn nhất (phút) và phân tích theo loại vận chuyển. from ≤ to và tối đa 366 ngày (400).")
    @GetMapping("/on-time-delivery")
    public OnTimeDeliveryReportResponse getOnTimeDelivery(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.getOnTimeDelivery(from, to);
    }

    /** Tổng quan cho dashboard. */
    @Operation(summary = "[LOGISTICS_MANAGER] Tổng quan (dashboard)",
            description = "Số đơn và chuyến theo trạng thái hiện tại, số chuyến đang chạy, sự cố đang mở (và số HIGH/CRITICAL), đề xuất đổi lộ trình chờ duyệt, "
                    + "cùng kết quả 30 ngày gần nhất: đơn hoàn tất, doanh thu theo loại tiền, tỷ lệ giao đúng hạn.")
    @GetMapping("/summary")
    public SummaryReportResponse getSummary() {
        return reportService.getSummary();
    }
}
