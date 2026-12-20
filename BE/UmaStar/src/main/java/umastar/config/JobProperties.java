package umastar.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import java.time.ZoneId;

/**
 * Ngưỡng và cấu hình của các tác vụ chạy nền ({@code ScheduledJobs}) đọc từ {@code application.properties} / {@code .env}.
 * Lịch chạy (cron) tính theo múi giờ {@link #zone}; ngưỡng cảnh báo GPS dùng chung {@code app.tracking.alert-cooldown-minutes}
 * cho thời gian chờ giữa hai cảnh báo.
 */
@Component
@Validated
@ConfigurationProperties(prefix = "app.jobs")
@Getter
@Setter
public class JobProperties {

    private static final String DEFAULT_ZONE = "Asia/Ho_Chi_Minh";

    /** Bật/tắt toàn bộ tác vụ chạy nền (đọc bởi cấu hình lập lịch; tắt khi chạy nhiều bản sao hoặc khi kiểm thử). */
    private boolean enabled = true;

    /** Múi giờ IANA của lịch cron và của ngày dùng để tính hạn giấy tờ; bỏ trống dùng Asia/Ho_Chi_Minh. */
    private String zone = DEFAULT_ZONE;

    /** Chuyến đang chạy không có vị trí GPS mới hơn số phút này thì cảnh báo mất tín hiệu (trừ xe AIR_STALL). */
    @Min(value = 1, message = "JOBS_GPS_LOST_MINUTES phải lớn hơn 0")
    private long gpsLostMinutes = 15;

    /** Điểm dừng tiếp theo chưa đến sau giờ dự kiến quá số phút này thì cảnh báo trễ mốc. */
    @Min(value = 0, message = "JOBS_DELAY_STOP_GRACE_MINUTES không được âm")
    private long delayStopGraceMinutes = 30;

    /** Sau một cảnh báo trễ của một chuyến, không phát lại cùng loại trong số phút này. */
    @Min(value = 0, message = "JOBS_DELAY_ALERT_COOLDOWN_MINUTES không được âm")
    private long delayAlertCooldownMinutes = 120;

    /** Biên bản bàn giao quá số ngày này mà khách chưa xác nhận thì tự xác nhận. */
    @Min(value = 1, message = "JOBS_AUTO_CONFIRM_DAYS phải lớn hơn 0")
    private long autoConfirmDays = 7;

    /** Đơn PENDING chờ duyệt quá số ngày này thì nhắc Manager. */
    @Min(value = 1, message = "JOBS_PENDING_ORDER_REMINDER_DAYS phải lớn hơn 0")
    private long pendingOrderReminderDays = 3;

    /** Thời gian chờ giữa hai lần nhắc duyệt cùng một đơn (giờ). */
    @Min(value = 1, message = "JOBS_PENDING_ORDER_REMINDER_COOLDOWN_HOURS phải lớn hơn 0")
    private long pendingOrderReminderCooldownHours = 24;

    /** Refresh token đã bị thu hồi quá số ngày này thì xóa (token chưa hết hạn mới bị thu hồi vẫn được giữ để phát hiện dùng lại). */
    @Min(value = 1, message = "JOBS_REVOKED_TOKEN_RETENTION_DAYS phải lớn hơn 0")
    private long revokedTokenRetentionDays = 30;

    @AssertTrue(message = "JOBS_ZONE phải là múi giờ IANA hợp lệ (vd. Asia/Ho_Chi_Minh)")
    public boolean isZoneValid() {
        return zone == null || zone.isBlank() || ZoneId.getAvailableZoneIds().contains(zone.trim());
    }

    /** Múi giờ đã chuẩn hóa; cấu hình trống thì dùng mặc định. */
    public ZoneId zoneId() {
        return ZoneId.of(zone == null || zone.isBlank() ? DEFAULT_ZONE : zone.trim());
    }
}
