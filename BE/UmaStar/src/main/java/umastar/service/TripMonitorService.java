package umastar.service;

/** Giám sát các chuyến đang chạy (tác vụ chạy nền, Flow 7): cảnh báo mất tín hiệu GPS và trễ giờ. */
public interface TripMonitorService {

    /**
     * Quét các chuyến DEPARTED / IN_TRANSIT và phát cảnh báo (thông báo INCIDENT_ALERT cho Coordinator phụ trách và các Manager):
     * <ul>
     *   <li>{@code [GPS_SIGNAL_LOST]}: vị trí GPS cuối (hoặc giờ xuất phát nếu chưa có vị trí nào) cũ hơn
     *       {@code app.jobs.gps-lost-minutes}; bỏ qua xe AIR_STALL. Thời gian chờ giữa hai cảnh báo theo
     *       {@code app.tracking.alert-cooldown-minutes}.</li>
     *   <li>{@code [DELAY_WARNING]}: quá giờ kết thúc dự kiến (báo thêm Customer) hoặc điểm dừng tiếp theo chưa đến sau giờ dự kiến
     *       quá {@code app.jobs.delay-stop-grace-minutes}. Thời gian chờ theo {@code app.jobs.delay-alert-cooldown-minutes}.</li>
     * </ul>
     * Chống trùng bằng {@link NotificationService#existsSince}. Chạy trong một giao dịch.
     */
    TripMonitorResult checkRunningTrips();

    /** Số cảnh báo mất GPS và số cảnh báo trễ giờ đã phát. */
    record TripMonitorResult(int gpsLostAlerts, int delayAlerts) {
    }
}
