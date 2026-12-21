package umastar.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Bật cơ chế {@code @Scheduled}; đặt {@code JOBS_ENABLED=false} để tắt toàn bộ tác vụ chạy nền (để trống hoặc không khai báo là bật). */
@Configuration
@EnableScheduling
@ConditionalOnExpression("!'${app.jobs.enabled:true}'.trim().equalsIgnoreCase('false')")
public class SchedulingConfig {
}
