package umastar.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import java.time.ZoneId;

/** Cấu hình báo cáo quản lý đọc từ {@code application.properties} / {@code .env}. */
@Component
@Validated
@ConfigurationProperties(prefix = "app.report")
@Getter
@Setter
public class ReportProperties {

    private static final String DEFAULT_ZONE = "Asia/Ho_Chi_Minh";

    /** Múi giờ IANA dùng để đổi khoảng ngày của báo cáo sang thời điểm và để chia tháng khi gom nhóm doanh thu; bỏ trống dùng Asia/Ho_Chi_Minh. */
    private String zone = DEFAULT_ZONE;

    /** Chuyến giao trễ không quá số phút này so với giờ kết thúc dự kiến vẫn được tính là đúng hạn. */
    @Min(value = 0, message = "REPORT_ON_TIME_TOLERANCE_MINUTES không được âm")
    private long onTimeToleranceMinutes = 30;

    @AssertTrue(message = "REPORT_ZONE phải là múi giờ IANA hợp lệ (vd. Asia/Ho_Chi_Minh)")
    public boolean isZoneValid() {
        return zone == null || zone.isBlank() || ZoneId.getAvailableZoneIds().contains(zone.trim());
    }

    /** Múi giờ báo cáo đã chuẩn hóa; cấu hình trống thì dùng mặc định. */
    public ZoneId zoneId() {
        return ZoneId.of(zone == null || zone.isBlank() ? DEFAULT_ZONE : zone.trim());
    }
}
