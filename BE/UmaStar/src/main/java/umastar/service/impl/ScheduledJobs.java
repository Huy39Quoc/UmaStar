package umastar.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import umastar.service.HandoverAutoConfirmService;
import umastar.service.MaintenanceService;
import umastar.service.ReminderService;
import umastar.service.TripMonitorService;

/**
 * Các tác vụ chạy nền (Flow 7). Lớp này chỉ điều phối: mỗi tác vụ gọi một service nghiệp vụ, ghi log kết quả và nuốt lỗi để một tác vụ
 * hỏng không làm dừng lịch của các tác vụ khác. Lịch cron tính theo {@code app.jobs.zone}; có thể ghi đè bằng các thuộc tính
 * {@code app.jobs.cleanup-cron}, {@code app.jobs.autoconfirm-cron}, {@code app.jobs.reminder-cron} và chu kỳ quét chuyến
 * {@code app.jobs.trip-monitor-interval-ms}. Tắt tất cả bằng {@code JOBS_ENABLED=false} (nên làm khi chạy nhiều bản sao của ứng dụng vì
 * chưa có khóa phân tán, các tác vụ sẽ chạy lặp ở mỗi bản sao).
 */
@Component
@ConditionalOnExpression("!'${app.jobs.enabled:true}'.trim().equalsIgnoreCase('false')")
public class ScheduledJobs {

    private static final Logger log = LoggerFactory.getLogger(ScheduledJobs.class);

    private final MaintenanceService maintenanceService;
    private final ReminderService reminderService;
    private final TripMonitorService tripMonitorService;
    private final HandoverAutoConfirmService autoConfirmService;

    public ScheduledJobs(MaintenanceService maintenanceService,
                         ReminderService reminderService,
                         TripMonitorService tripMonitorService,
                         HandoverAutoConfirmService autoConfirmService) {
        this.maintenanceService = maintenanceService;
        this.reminderService = reminderService;
        this.tripMonitorService = tripMonitorService;
        this.autoConfirmService = autoConfirmService;
    }

    /** 03:00 mỗi ngày: dọn refresh token và mã đặt lại mật khẩu quá hạn. */
    @Scheduled(cron = "#{@jobProperties.cleanupCronOrDefault()}", zone = "#{@jobProperties.zoneId().getId()}")
    public void cleanupExpiredCredentials() {
        run("cleanup-credentials", () -> {
            MaintenanceService.CleanupResult r = maintenanceService.cleanupExpiredCredentials();
            log.info("Dọn xác thực: xóa {} refresh token, dọn {} mã đặt lại mật khẩu", r.refreshTokensDeleted(), r.resetTokensCleared());
        });
    }

    /** 03:30 mỗi ngày: tự xác nhận các biên bản khách không phản hồi. */
    @Scheduled(cron = "#{@jobProperties.autoconfirmCronOrDefault()}", zone = "#{@jobProperties.zoneId().getId()}")
    public void autoConfirmHandovers() {
        run("auto-confirm-handovers", () -> log.info("Tự xác nhận bàn giao: {} biên bản", autoConfirmService.autoConfirmOverdue()));
    }

    /** 08:00 mỗi ngày: nhắc giấy tờ sắp hết hạn, giấy tờ còn thiếu và đơn chờ duyệt. Ba việc chạy độc lập nhau. */
    @Scheduled(cron = "#{@jobProperties.reminderCronOrDefault()}", zone = "#{@jobProperties.zoneId().getId()}")
    public void sendReminders() {
        run("remind-expiring-documents", () -> log.info("Nhắc giấy tờ sắp hết hạn: {} đơn", reminderService.remindExpiringDocuments()));
        run("remind-missing-documents", () -> log.info("Nhắc bổ sung giấy tờ: {} đơn", reminderService.remindMissingDocuments()));
        run("remind-pending-orders", () -> log.info("Nhắc duyệt đơn chờ: {} đơn", reminderService.remindPendingOrders()));
    }

    /** Mặc định 10 phút một lần (tính từ lúc lần trước kết thúc): cảnh báo mất GPS và trễ giờ. */
    @Scheduled(fixedDelayString = "#{@jobProperties.tripMonitorIntervalMs}",
            initialDelayString = "#{@jobProperties.tripMonitorInitialDelayMs}")
    public void monitorRunningTrips() {
        run("monitor-running-trips", () -> {
            TripMonitorService.TripMonitorResult r = tripMonitorService.checkRunningTrips();
            if (r.gpsLostAlerts() > 0 || r.delayAlerts() > 0) {
                log.info("Giám sát chuyến: {} cảnh báo mất GPS, {} cảnh báo trễ giờ", r.gpsLostAlerts(), r.delayAlerts());
            }
        });
    }

    private void run(String name, Runnable task) {
        try {
            task.run();
        } catch (RuntimeException e) {
            log.error("Tác vụ nền {} thất bại", name, e);
        }
    }
}
