package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.config.ReportProperties;
import umastar.dto.response.CostReportResponse;
import umastar.dto.response.OnTimeDeliveryReportResponse;
import umastar.dto.response.RevenueReportResponse;
import umastar.dto.response.SummaryReportResponse;
import umastar.enums.OrderStatus;
import umastar.enums.ReportGroupBy;
import umastar.enums.TransportType;
import umastar.enums.TripStatus;
import umastar.service.ReportExportService;
import umastar.service.ReportService;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportExportServiceImplTest {

    @Mock
    private ReportService reportService;

    private ReportExportServiceImpl service() {
        ReportProperties props = new ReportProperties();
        props.setZone("Asia/Ho_Chi_Minh");
        return new ReportExportServiceImpl(reportService, props);
    }

    @Test
    void exportsAllFourReportsAsUtf8BomCsvWithExpectedFilenames() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 20);

        when(reportService.getRevenue(from, to, "month")).thenReturn(new RevenueReportResponse(
                from, to, ReportGroupBy.MONTH,
                List.of(new RevenueReportResponse.Group("2026-12", "=FormulaLabel", "USD", 2, new BigDecimal("3000.00"))),
                List.of(new RevenueReportResponse.CurrencyTotal("USD", 2, new BigDecimal("3000.00")))));
        ReportExportService.ExportedFile rev = service().exportRevenue(from, to, "month");
        assertEquals("revenue_2026-12-01_2026-12-20.csv", rev.filename());
        assertEquals("text/csv; charset=UTF-8", rev.contentType());
        String revCsv = new String(rev.content(), StandardCharsets.UTF_8);
        assertTrue(revCsv.startsWith("\uFEFF"));
        assertTrue(revCsv.contains("'=FormulaLabel"));
        assertTrue(revCsv.contains("TỔNG,,Tổng cộng,USD,2,3000.00"));

        when(reportService.getCosts(from, to)).thenReturn(new CostReportResponse(
                from, to,
                List.of(new CostReportResponse.CurrencySummary("USD", 1, 1, new BigDecimal("1000"),
                        new BigDecimal("1200"), new BigDecimal("200"), new BigDecimal("150"))),
                List.of(new CostReportResponse.Overrun(UUID.randomUUID(), "ORD-1", "USD",
                        new BigDecimal("1000"), new BigDecimal("1200"), new BigDecimal("200"), new BigDecimal("150")))));
        ReportExportService.ExportedFile costs = service().exportCosts(from, to);
        assertEquals("costs_2026-12-01_2026-12-20.csv", costs.filename());
        assertTrue(new String(costs.content(), StandardCharsets.UTF_8).contains("ORD-1,USD,1000,1200,200,150"));

        when(reportService.getOnTimeDelivery(from, to)).thenReturn(new OnTimeDeliveryReportResponse(
                from, to, 30, 2, 2, 1, 1, new BigDecimal("50.0"), 45L, 45L,
                List.of(new OnTimeDeliveryReportResponse.TransportTypeBreakdown(
                        TransportType.DOMESTIC, 2, 1, 1, new BigDecimal("50.0")))));
        ReportExportService.ExportedFile otd = service().exportOnTimeDelivery(from, to);
        assertEquals("on-time-delivery_2026-12-01_2026-12-20.csv", otd.filename());
        assertTrue(new String(otd.content(), StandardCharsets.UTF_8).contains("DOMESTIC,,2,1,1,50.0,,,"));

        Map<OrderStatus, Long> orders = new EnumMap<>(OrderStatus.class);
        orders.put(OrderStatus.COMPLETED, 3L);
        Map<TripStatus, Long> trips = new EnumMap<>(TripStatus.class);
        trips.put(TripStatus.IN_TRANSIT, 1L);
        when(reportService.getSummary()).thenReturn(new SummaryReportResponse(
                Instant.parse("2026-12-20T05:00:00Z"), orders, trips, 1, 2, 1, 0,
                new SummaryReportResponse.Last30Days(from, to, 3,
                        List.of(new RevenueReportResponse.CurrencyTotal("USD", 3, new BigDecimal("4500.00"))),
                        new BigDecimal("100.0"))));
        ReportExportService.ExportedFile sum = service().exportSummary();
        assertEquals("summary_2026-12-20.csv", sum.filename());
        assertTrue(new String(sum.content(), StandardCharsets.UTF_8).contains("30 ngày gần nhất - doanh thu USD,4500.00"));
    }
}

