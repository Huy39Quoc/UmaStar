package umastar.enums;

import java.util.Locale;
import java.util.Optional;

/** Cách gom nhóm của báo cáo doanh thu: theo tháng, theo khách hàng hoặc theo loại vận chuyển. */
public enum ReportGroupBy {
    MONTH,
    CUSTOMER,
    TRANSPORT_TYPE;

    /** Nhận {@code month}, {@code customer}, {@code transportType} (không phân biệt hoa thường, chấp nhận cả {@code transport_type}). */
    public static Optional<ReportGroupBy> parse(String value) {
        if (value == null) {
            return Optional.empty();
        }
        return switch (value.trim().replace("_", "").toLowerCase(Locale.ROOT)) {
            case "month" -> Optional.of(MONTH);
            case "customer" -> Optional.of(CUSTOMER);
            case "transporttype" -> Optional.of(TRANSPORT_TYPE);
            default -> Optional.empty();
        };
    }
}
