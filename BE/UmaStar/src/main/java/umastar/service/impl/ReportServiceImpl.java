package umastar.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
import umastar.service.ReportService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class ReportServiceImpl implements ReportService {

    /** Số ngày tối đa của một khoảng báo cáo (tính cả hai đầu). */
    static final int MAX_RANGE_DAYS = 366;
    static final int TOP_OVERRUNS = 10;
    private static final int SUMMARY_DAYS = 30;
    private static final List<IncidentStatus> OPEN_INCIDENT_STATUSES = List.of(IncidentStatus.OPEN, IncidentStatus.HANDLING);
    private static final List<Severity> HIGH_SEVERITIES = List.of(Severity.HIGH, Severity.CRITICAL);
    private static final String DEFAULT_CURRENCY = "USD";

    private final ReportRepository reportRepository;
    private final ReportProperties properties;
    private final Clock clock;

    @Autowired
    public ReportServiceImpl(ReportRepository reportRepository, ReportProperties properties) {
        this(reportRepository, properties, Clock.systemUTC());
    }

    ReportServiceImpl(ReportRepository reportRepository, ReportProperties properties, Clock clock) {
        this.reportRepository = reportRepository;
        this.properties = properties;
        this.clock = clock;
    }

    // ===================== doanh thu =====================

    @Override
    @Transactional(readOnly = true)
    public RevenueReportResponse getRevenue(LocalDate from, LocalDate to, String groupBy) {
        Window window = window(from, to);
        ReportGroupBy by = groupBy == null || groupBy.isBlank()
                ? ReportGroupBy.MONTH
                : ReportGroupBy.parse(groupBy).orElseThrow(() -> new AppException(ErrorCode.REPORT_INVALID_GROUP_BY,
                        "groupBy phải là month, customer hoặc transportType"));
        List<CompletedOrderRevenueRow> rows = reportRepository.findCompletedOrders(OrderStatus.COMPLETED, window.start(), window.end());
        return new RevenueReportResponse(from, to, by, revenueGroups(rows, by), revenueTotals(rows));
    }

    private List<RevenueReportResponse.Group> revenueGroups(List<CompletedOrderRevenueRow> rows, ReportGroupBy by) {
        ZoneId zone = properties.zoneId();
        record GroupKey(String key, String label, String currency) {
        }
        Map<GroupKey, Accumulator> groups = new LinkedHashMap<>();
        for (CompletedOrderRevenueRow row : rows) {
            GroupKey key = switch (by) {
                case MONTH -> {
                    String month = YearMonth.from(row.completedAt().atZone(zone)).toString();
                    yield new GroupKey(month, month, currencyOf(row.currency()));
                }
                case CUSTOMER -> new GroupKey(String.valueOf(row.customerId()), row.customerName(), currencyOf(row.currency()));
                case TRANSPORT_TYPE -> new GroupKey(row.transportType().name(), row.transportType().name(), currencyOf(row.currency()));
            };
            groups.computeIfAbsent(key, k -> new Accumulator()).add(row.quotedPrice());
        }
        Comparator<RevenueReportResponse.Group> order = by == ReportGroupBy.MONTH
                ? Comparator.comparing(RevenueReportResponse.Group::key).thenComparing(RevenueReportResponse.Group::currency)
                : Comparator.comparing(RevenueReportResponse.Group::totalRevenue, Comparator.reverseOrder())
                        .thenComparing(RevenueReportResponse.Group::label, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(RevenueReportResponse.Group::currency);
        return groups.entrySet().stream()
                .map(e -> new RevenueReportResponse.Group(e.getKey().key(), e.getKey().label(), e.getKey().currency(),
                        e.getValue().count, e.getValue().total))
                .sorted(order)
                .toList();
    }

    private List<RevenueReportResponse.CurrencyTotal> revenueTotals(List<CompletedOrderRevenueRow> rows) {
        Map<String, Accumulator> totals = new TreeMap<>();
        for (CompletedOrderRevenueRow row : rows) {
            totals.computeIfAbsent(currencyOf(row.currency()), c -> new Accumulator()).add(row.quotedPrice());
        }
        return totals.entrySet().stream()
                .map(e -> new RevenueReportResponse.CurrencyTotal(e.getKey(), e.getValue().count, e.getValue().total))
                .toList();
    }

    // ===================== chi phí =====================

    @Override
    @Transactional(readOnly = true)
    public CostReportResponse getCosts(LocalDate from, LocalDate to) {
        Window window = window(from, to);
        List<DeliveredOrderRow> rows = reportRepository.findDeliveredOrders(
                List.of(OrderStatus.DELIVERED, OrderStatus.COMPLETED), window.start(), window.end());
        Map<UUID, BigDecimal> extraByOrder = new LinkedHashMap<>();
        if (!rows.isEmpty()) {
            List<UUID> orderIds = rows.stream().map(DeliveredOrderRow::orderId).toList();
            for (OrderExtraCostRow extra : reportRepository.sumExtraCostByOrder(ChangeRequestStatus.APPROVED, orderIds)) {
                extraByOrder.put(extra.orderId(), extra.extraCost() == null ? BigDecimal.ZERO : extra.extraCost());
            }
        }

        Map<String, CostAccumulator> byCurrency = new TreeMap<>();
        List<CostReportResponse.Overrun> overruns = new ArrayList<>();
        for (DeliveredOrderRow row : rows) {
            String currency = currencyOf(row.currency());
            BigDecimal extra = extraByOrder.getOrDefault(row.orderId(), BigDecimal.ZERO);
            CostAccumulator acc = byCurrency.computeIfAbsent(currency, c -> new CostAccumulator());
            acc.orderCount++;
            acc.extra = acc.extra.add(extra);
            if (row.actualCost() != null) {
                acc.withActual++;
                acc.actual = acc.actual.add(row.actualCost());
                acc.quoted = acc.quoted.add(row.quotedPrice() == null ? BigDecimal.ZERO : row.quotedPrice());
                BigDecimal variance = row.actualCost().subtract(row.quotedPrice() == null ? BigDecimal.ZERO : row.quotedPrice());
                if (row.quotedPrice() != null && variance.signum() > 0) {
                    overruns.add(new CostReportResponse.Overrun(row.orderId(), row.orderCode(), currency,
                            row.quotedPrice(), row.actualCost(), variance, extra));
                }
            }
        }
        List<CostReportResponse.CurrencySummary> summaries = byCurrency.entrySet().stream()
                .map(e -> new CostReportResponse.CurrencySummary(e.getKey(), e.getValue().orderCount, e.getValue().withActual,
                        e.getValue().quoted, e.getValue().actual, e.getValue().actual.subtract(e.getValue().quoted), e.getValue().extra))
                .toList();
        List<CostReportResponse.Overrun> top = overruns.stream()
                .sorted(Comparator.comparing(CostReportResponse.Overrun::variance, Comparator.reverseOrder())
                        .thenComparing(CostReportResponse.Overrun::orderCode))
                .limit(TOP_OVERRUNS)
                .toList();
        return new CostReportResponse(from, to, summaries, top);
    }

    // ===================== giao đúng hạn =====================

    @Override
    @Transactional(readOnly = true)
    public OnTimeDeliveryReportResponse getOnTimeDelivery(LocalDate from, LocalDate to) {
        return onTimeDelivery(from, to);
    }

    private OnTimeDeliveryReportResponse onTimeDelivery(LocalDate from, LocalDate to) {
        Window window = window(from, to);
        List<DeliveredTripRow> trips = reportRepository.findTripsEndedBetween(TripStatus.DELIVERED, window.start(), window.end());
        long tolerance = properties.getOnTimeToleranceMinutes();
        Duration toleranceDuration = Duration.ofMinutes(tolerance);

        long scheduled = 0;
        long onTime = 0;
        long late = 0;
        long delaySum = 0;
        long delayMax = 0;
        Map<TransportType, long[]> byType = new EnumMap<>(TransportType.class);
        for (DeliveredTripRow trip : trips) {
            if (trip.plannedEnd() == null || trip.actualEnd() == null) {
                continue;
            }
            scheduled++;
            long[] counts = byType.computeIfAbsent(trip.transportType(), t -> new long[2]); // [đúng hạn, trễ]
            if (!trip.actualEnd().isAfter(trip.plannedEnd().plus(toleranceDuration))) {
                onTime++;
                counts[0]++;
            } else {
                late++;
                counts[1]++;
                long delay = Duration.between(trip.plannedEnd(), trip.actualEnd()).toMinutes();
                delaySum += delay;
                delayMax = Math.max(delayMax, delay);
            }
        }
        List<OnTimeDeliveryReportResponse.TransportTypeBreakdown> breakdown = byType.entrySet().stream()
                .map(e -> new OnTimeDeliveryReportResponse.TransportTypeBreakdown(e.getKey(), e.getValue()[0] + e.getValue()[1],
                        e.getValue()[0], e.getValue()[1], percent(e.getValue()[0], e.getValue()[0] + e.getValue()[1])))
                .toList();
        return new OnTimeDeliveryReportResponse(from, to, tolerance, trips.size(), scheduled, onTime, late,
                percent(onTime, scheduled),
                late == 0 ? null : Math.round((double) delaySum / late),
                late == 0 ? null : delayMax,
                breakdown);
    }

    // ===================== tổng quan =====================

    @Override
    @Transactional(readOnly = true)
    public SummaryReportResponse getSummary() {
        Instant now = clock.instant();
        LocalDate today = now.atZone(properties.zoneId()).toLocalDate();
        LocalDate from = today.minusDays(SUMMARY_DAYS - 1L);

        Map<OrderStatus, Long> orders = new EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) {
            orders.put(s, 0L);
        }
        for (OrderStatusCount c : reportRepository.countOrdersByStatus()) {
            orders.put(c.status(), c.count());
        }
        Map<TripStatus, Long> trips = new EnumMap<>(TripStatus.class);
        for (TripStatus s : TripStatus.values()) {
            trips.put(s, 0L);
        }
        for (TripStatusCount c : reportRepository.countTripsByStatus()) {
            trips.put(c.status(), c.count());
        }
        long active = trips.get(TripStatus.DEPARTED) + trips.get(TripStatus.IN_TRANSIT);

        Window window = window(from, today);
        List<CompletedOrderRevenueRow> completed = reportRepository.findCompletedOrders(OrderStatus.COMPLETED, window.start(), window.end());
        List<RevenueReportResponse.CurrencyTotal> revenue = revenueTotals(completed);
        SummaryReportResponse.Last30Days last30 = new SummaryReportResponse.Last30Days(from, today, completed.size(), revenue,
                onTimeDelivery(from, today).onTimeRatePercent());

        return new SummaryReportResponse(now, orders, trips, active,
                reportRepository.countIncidentsByStatus(OPEN_INCIDENT_STATUSES),
                reportRepository.countIncidentsByStatusAndSeverity(OPEN_INCIDENT_STATUSES, HIGH_SEVERITIES),
                reportRepository.countRouteChanges(ChangeRequestStatus.PENDING),
                last30);
    }

    // ===================== hỗ trợ =====================

    /** Khoảng ngày {@code [from, to]} đã kiểm tra, đổi sang thời điểm nửa mở {@code [start, end)} theo múi giờ báo cáo. */
    private Window window(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new AppException(ErrorCode.REPORT_INVALID_RANGE, "Vui lòng nhập đủ from và to");
        }
        if (from.isAfter(to)) {
            throw new AppException(ErrorCode.REPORT_INVALID_RANGE, "from không được sau to");
        }
        if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_RANGE_DAYS) {
            throw new AppException(ErrorCode.REPORT_INVALID_RANGE, "Khoảng thời gian báo cáo tối đa " + MAX_RANGE_DAYS + " ngày");
        }
        ZoneId zone = properties.zoneId();
        return new Window(from.atStartOfDay(zone).toInstant(), to.plusDays(1).atStartOfDay(zone).toInstant());
    }

    /** Phần trăm một chữ số thập phân; {@code null} khi không có mẫu số. */
    private static BigDecimal percent(long part, long whole) {
        if (whole == 0) {
            return null;
        }
        return BigDecimal.valueOf(part * 100L).divide(BigDecimal.valueOf(whole), 1, RoundingMode.HALF_UP);
    }

    private static String currencyOf(String currency) {
        return currency == null || currency.isBlank() ? DEFAULT_CURRENCY : currency;
    }

    private record Window(Instant start, Instant end) {
    }

    /** Cộng dồn số đơn và tiền; giá trị thiếu coi là 0. */
    private static final class Accumulator {
        private long count;
        private BigDecimal total = BigDecimal.ZERO;

        void add(BigDecimal amount) {
            count++;
            if (amount != null) {
                total = total.add(amount);
            }
        }
    }

    private static final class CostAccumulator {
        private long orderCount;
        private long withActual;
        private BigDecimal quoted = BigDecimal.ZERO;
        private BigDecimal actual = BigDecimal.ZERO;
        private BigDecimal extra = BigDecimal.ZERO;
    }
}
