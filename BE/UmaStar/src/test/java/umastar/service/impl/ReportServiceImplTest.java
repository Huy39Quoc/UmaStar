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
import umastar.enums.ChangeRequestStatus;
import umastar.enums.IncidentStatus;
import umastar.enums.OrderStatus;
import umastar.enums.ReportGroupBy;
import umastar.enums.Severity;
import umastar.enums.TransportType;
import umastar.enums.TripStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.repository.ReportRepository;
import umastar.repository.projection.CompletedOrderRevenueRow;
import umastar.repository.projection.DeliveredOrderRow;
import umastar.repository.projection.DeliveredTripRow;
import umastar.repository.projection.OrderExtraCostRow;
import umastar.repository.projection.OrderStatusCount;
import umastar.repository.projection.TripStatusCount;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-20T05:00:00Z");

    @Mock
    private ReportRepository reportRepository;

    private ReportServiceImpl service() {
        ReportProperties props = new ReportProperties();
        props.setZone("Asia/Ho_Chi_Minh");
        props.setOnTimeToleranceMinutes(30);
        return new ReportServiceImpl(reportRepository, props, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void revenueValidatesWindowAndGroupByAndKeepsCurrenciesSeparate() {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 12, 31);

        assertEquals(ErrorCode.REPORT_INVALID_RANGE,
                assertThrows(AppException.class, () -> service().getRevenue(to, from, null)).getErrorCode());
        assertEquals(ErrorCode.REPORT_INVALID_RANGE,
                assertThrows(AppException.class, () -> service().getRevenue(from, from.plusDays(366), null)).getErrorCode());
        assertEquals(ErrorCode.REPORT_INVALID_GROUP_BY,
                assertThrows(AppException.class, () -> service().getRevenue(from, to, "invalid")).getErrorCode());

        UUID c1 = UUID.randomUUID();
        UUID c2 = UUID.randomUUID();
        // 2026-11-30T18:00:00Z is 2026-12-01T01:00:00+07:00 in Asia/Ho_Chi_Minh -> belongs to 2026-12!
        Instant tzBoundaryDec = Instant.parse("2026-11-30T18:00:00Z");
        when(reportRepository.findCompletedOrders(eq(OrderStatus.COMPLETED), any(), any())).thenReturn(List.of(
                new CompletedOrderRevenueRow(UUID.randomUUID(), c1, "CLB A", TransportType.DOMESTIC, "USD",
                        new BigDecimal("1000.00"), tzBoundaryDec),
                new CompletedOrderRevenueRow(UUID.randomUUID(), c2, "CLB B", TransportType.INTERNATIONAL, "VND",
                        new BigDecimal("50000000.00"), Instant.parse("2026-12-10T10:00:00Z")),
                new CompletedOrderRevenueRow(UUID.randomUUID(), c1, "CLB A", TransportType.DOMESTIC, "USD",
                        null, Instant.parse("2026-12-12T10:00:00Z"))));

        RevenueReportResponse res = service().getRevenue(from, to, null);
        assertEquals(ReportGroupBy.MONTH, res.groupBy());
        assertEquals(2, res.groups().size());
        assertEquals("2026-12", res.groups().get(0).key());
        assertEquals("USD", res.groups().get(0).currency());
        assertEquals(2, res.groups().get(0).orderCount());
        assertEquals(new BigDecimal("1000.00"), res.groups().get(0).totalRevenue());
        assertEquals("VND", res.totals().get(1).currency());
    }

    @Test
    void costsComputesVarianceOnlyForOrdersWithActualCostAndSortsTopOverruns() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 20);
        UUID o1 = UUID.randomUUID();
        UUID o2 = UUID.randomUUID();
        UUID o3 = UUID.randomUUID();

        when(reportRepository.findDeliveredOrders(any(), any(), any())).thenReturn(List.of(
                new DeliveredOrderRow(o1, "ORD-1", "USD", new BigDecimal("1000.00"), new BigDecimal("1300.00"), NOW),
                new DeliveredOrderRow(o2, "ORD-2", "USD", new BigDecimal("2000.00"), null, NOW),
                new DeliveredOrderRow(o3, "ORD-3", "USD", new BigDecimal("1500.00"), new BigDecimal("1600.00"), NOW)));
        when(reportRepository.sumExtraCostByOrder(eq(ChangeRequestStatus.APPROVED), any()))
                .thenReturn(List.of(new OrderExtraCostRow(o2, new BigDecimal("250.00"))));

        CostReportResponse res = service().getCosts(from, to);
        assertEquals(1, res.summaries().size());
        CostReportResponse.CurrencySummary usd = res.summaries().get(0);
        assertEquals(3, usd.orderCount());
        assertEquals(2, usd.ordersWithActualCost());
        assertEquals(new BigDecimal("2500.00"), usd.totalQuotedPrice());
        assertEquals(new BigDecimal("2900.00"), usd.totalActualCost());
        assertEquals(new BigDecimal("400.00"), usd.variance());
        assertEquals(new BigDecimal("250.00"), usd.totalApprovedExtraCost());

        assertEquals(2, res.topOverruns().size());
        assertEquals("ORD-1", res.topOverruns().get(0).orderCode());
        assertEquals(new BigDecimal("300.00"), res.topOverruns().get(0).variance());
    }

    @Test
    void onTimeDeliveryRespectsToleranceAndHandlesEmptyAndDelays() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 20);
        Instant planned = Instant.parse("2026-12-10T10:00:00Z");

        when(reportRepository.findTripsEndedBetween(eq(TripStatus.DELIVERED), any(), any())).thenReturn(List.of(
                new DeliveredTripRow(UUID.randomUUID(), TransportType.DOMESTIC, planned, planned.plusSeconds(30 * 60L)),
                new DeliveredTripRow(UUID.randomUUID(), TransportType.DOMESTIC, planned, planned.plusSeconds(31 * 60L)),
                new DeliveredTripRow(UUID.randomUUID(), TransportType.INTERNATIONAL, planned, planned.plusSeconds(61 * 60L)),
                new DeliveredTripRow(UUID.randomUUID(), TransportType.DOMESTIC, null, planned)));

        OnTimeDeliveryReportResponse res = service().getOnTimeDelivery(from, to);
        assertEquals(4, res.deliveredTrips());
        assertEquals(3, res.scheduledTrips());
        assertEquals(1, res.onTimeTrips());
        assertEquals(2, res.lateTrips());
        assertEquals(new BigDecimal("33.3"), res.onTimeRatePercent());
        assertEquals(46L, res.averageDelayMinutes());
        assertEquals(61L, res.maxDelayMinutes());
        assertEquals(2, res.byTransportType().size());

        when(reportRepository.findTripsEndedBetween(eq(TripStatus.DELIVERED), any(), any())).thenReturn(List.of());
        assertNull(service().getOnTimeDelivery(from, to).onTimeRatePercent());
    }

    @Test
    void summaryPopulatesAllEnumKeysAndLast30DaysWindow() {
        when(reportRepository.countOrdersByStatus()).thenReturn(List.of(new OrderStatusCount(OrderStatus.COMPLETED, 4L)));
        when(reportRepository.countTripsByStatus()).thenReturn(List.of(
                new TripStatusCount(TripStatus.DEPARTED, 1L),
                new TripStatusCount(TripStatus.IN_TRANSIT, 2L)));
        when(reportRepository.countIncidentsByStatus(List.of(IncidentStatus.OPEN, IncidentStatus.HANDLING))).thenReturn(3L);
        when(reportRepository.countIncidentsByStatusAndSeverity(
                List.of(IncidentStatus.OPEN, IncidentStatus.HANDLING),
                List.of(Severity.HIGH, Severity.CRITICAL))).thenReturn(1L);
        when(reportRepository.countRouteChanges(ChangeRequestStatus.PENDING)).thenReturn(2L);
        when(reportRepository.findCompletedOrders(eq(OrderStatus.COMPLETED), any(), any())).thenReturn(List.of());
        when(reportRepository.findTripsEndedBetween(eq(TripStatus.DELIVERED), any(), any())).thenReturn(List.of());

        SummaryReportResponse summary = service().getSummary();
        assertEquals(OrderStatus.values().length, summary.ordersByStatus().size());
        assertEquals(4L, summary.ordersByStatus().get(OrderStatus.COMPLETED));
        assertEquals(0L, summary.ordersByStatus().get(OrderStatus.PENDING));
        assertEquals(3L, summary.activeTrips());
        assertEquals(3L, summary.openIncidents());
        assertEquals(1L, summary.highSeverityOpenIncidents());
        assertEquals(2L, summary.pendingRouteChanges());
        assertEquals(LocalDate.of(2026, 11, 21), summary.last30Days().from());
        assertEquals(LocalDate.of(2026, 12, 20), summary.last30Days().to());
    }
}

