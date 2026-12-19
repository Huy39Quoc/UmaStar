package umastar.config;

import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

/** Cấu hình nghiệp vụ đơn vận chuyển đọc từ {@code application.properties} / {@code .env}. */
@Component
@Validated
@ConfigurationProperties(prefix = "app.order")
@Getter
@Setter
public class OrderProperties {

    /** Số ngày tối thiểu khách hàng phải đặt trước so với thời gian khởi hành mong muốn. */
    @Min(value = 0, message = "ORDER_MIN_ADVANCE_DAYS không được âm")
    private int minAdvanceDays = 3;
}

