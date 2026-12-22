package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.response.CostReportResponse;
import umastar.dto.response.OnTimeDeliveryReportResponse;
import umastar.dto.response.RevenueReportResponse;
import umastar.dto.response.SummaryReportResponse;
import umastar.service.ReportExportService;
import umastar.service.ReportService;

import java.time.LocalDate;

/** Báo cáo quản lý (Flow 7): chỉ Logistics Manager xem. */
@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports", description = "Báo cáo quản lý — [LOGISTICS_MANAGER]")
@PreAuthorize("hasRole('LOGISTICS_MANAGER')")
public class ReportController {

    private final ReportService reportService;
    private final ReportExportService exportService;

    public ReportController(ReportService reportService, ReportExportService exportService) {
        this.reportService = reportService;
        this.exportService = exportService;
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

    // ===================== tải file CSV =====================

    /** Tải báo cáo doanh thu dạng CSV. */
    @Operation(summary = "[LOGISTICS_MANAGER] Tải báo cáo doanh thu (CSV)",
            description = "Cùng tham số và ràng buộc với GET /reports/revenue nhưng trả về tệp CSV để tải xuống (Content-Disposition: attachment, UTF-8 có BOM, mở được bằng Excel). "
                    + "Ô văn bản bắt đầu bằng = + - @ được thêm dấu ' để không bị hiểu là công thức.")
    @GetMapping("/revenue/export")
    public ResponseEntity<byte[]> exportRevenue(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                                @RequestParam(required = false) String groupBy) {
        return download(exportService.exportRevenue(from, to, groupBy));
    }

    /** Tải báo cáo chi phí dạng CSV. */
    @Operation(summary = "[LOGISTICS_MANAGER] Tải báo cáo chi phí (CSV)",
            description = "Cùng tham số và ràng buộc với GET /reports/costs; hai bảng (theo loại tiền và đơn vượt giá báo) cách nhau một dòng trống.")
    @GetMapping("/costs/export")
    public ResponseEntity<byte[]> exportCosts(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return download(exportService.exportCosts(from, to));
    }

    /** Tải báo cáo giao đúng hạn dạng CSV. */
    @Operation(summary = "[LOGISTICS_MANAGER] Tải báo cáo giao đúng hạn (CSV)",
            description = "Cùng tham số và ràng buộc với GET /reports/on-time-delivery; một dòng tổng và một dòng cho mỗi loại vận chuyển.")
    @GetMapping("/on-time-delivery/export")
    public ResponseEntity<byte[]> exportOnTimeDelivery(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return download(exportService.exportOnTimeDelivery(from, to));
    }

    /** Tải tổng quan dạng CSV. */
    @Operation(summary = "[LOGISTICS_MANAGER] Tải tổng quan (CSV)",
            description = "Như GET /reports/summary nhưng là bảng hai cột (chỉ số, giá trị) để tải xuống.")
    @GetMapping("/summary/export")
    public ResponseEntity<byte[]> exportSummary() {
        return download(exportService.exportSummary());
    }

    /** Trả tệp như một lần tải xuống: {@code attachment} để trình duyệt lưu tệp thay vì hiển thị, không cho lưu đệm vì có số liệu kinh doanh; tên tệp chỉ gồm ASCII nên không cần mã hóa RFC 5987. */
    private static ResponseEntity<byte[]> download(ReportExportService.ExportedFile file) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file.filename()).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .contentType(MediaType.parseMediaType(file.contentType()))
                .contentLength(file.content().length)
                .body(file.content());
    }
}
