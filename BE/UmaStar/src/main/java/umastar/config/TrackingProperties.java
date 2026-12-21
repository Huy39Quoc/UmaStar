package umastar.config;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

/** Ngưỡng theo dõi GPS và cảnh báo chuyến đang chạy, đọc từ {@code application.properties} / {@code .env}. */
@Component
@Validated
@ConfigurationProperties(prefix = "app.tracking")
@Getter
@Setter
public class TrackingProperties {

    /** Khoảng cách tối thiểu giữa hai lần cập nhật vị trí của một chuyến (giây); gửi dày hơn bị từ chối. */
    @Min(value = 0, message = "TRACKING_MIN_UPDATE_INTERVAL_SECONDS không được âm")
    private long minUpdateIntervalSeconds = 10;

    /** Điểm mới được lưu vào lịch sử khi đã di chuyển tối thiểu số mét này so với điểm lưu trước... */
    @Min(value = 0, message = "TRACKING_HISTORY_MIN_DISTANCE_METERS không được âm")
    private double historyMinDistanceMeters = 100;

    /** ...hoặc khi đã quá số giây này kể từ điểm lưu trước (để xe đứng yên vẫn có dấu vết theo thời gian). */
    @Min(value = 1, message = "TRACKING_HISTORY_MIN_INTERVAL_SECONDS phải lớn hơn 0")
    private long historyMinIntervalSeconds = 60;

    /** Xe cách đường nối các điểm dừng quá số km này thì cảnh báo lệch tuyến. */
    @DecimalMin(value = "0.1", message = "TRACKING_ROUTE_DEVIATION_KM phải từ 0.1")
    private double routeDeviationKm = 30;

    /** Xe đứng yên quá số phút này ngoài các điểm dừng thì cảnh báo dừng bất thường. */
    @Min(value = 1, message = "TRACKING_UNEXPECTED_STOP_MINUTES phải lớn hơn 0")
    private long unexpectedStopMinutes = 15;

    /** Các điểm GPS trong khoảng thời gian trên đều nằm trong bán kính này (mét) thì coi là đứng yên, bù sai số GPS. */
    @DecimalMin(value = "1", message = "TRACKING_STATIONARY_RADIUS_METERS phải từ 1")
    private double stationaryRadiusMeters = 150;

    /** Xe ở trong bán kính này (mét) quanh một điểm dừng của lịch trình thì không coi là dừng bất thường. */
    @Min(value = 0, message = "TRACKING_STOP_GEOFENCE_METERS không được âm")
    private double stopGeofenceMeters = 1000;

    /** Sau khi phát một cảnh báo, không phát lại cảnh báo cùng loại trên chuyến đó trong số phút này (và khi còn cảnh báo chưa xử lý). */
    @Min(value = 0, message = "TRACKING_ALERT_COOLDOWN_MINUTES không được âm")
    private long alertCooldownMinutes = 30;
}
