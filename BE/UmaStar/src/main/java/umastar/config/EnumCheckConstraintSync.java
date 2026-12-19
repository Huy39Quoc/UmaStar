package umastar.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import umastar.enums.IncidentType;
import umastar.enums.NotificationType;
import umastar.enums.TripLogStatus;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Hibernate {@code ddl-auto=update} chỉ tạo CHECK constraint cho cột {@code @Enumerated(EnumType.STRING)} lúc tạo bảng lần đầu,
 * không tự cập nhật khi bổ sung hằng số enum mới (ví dụ thêm {@code ROUTE_DEVIATION}, {@code UNEXPECTED_STOP} vào {@link IncidentType}).
 * Thành phần này đồng bộ lại CHECK constraint trên PostgreSQL lúc khởi động để DB cũ không lỗi khi ghi giá trị enum mới.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class EnumCheckConstraintSync implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(EnumCheckConstraintSync.class);

    private record EnumConstraint(String table, String column, String constraintName, Class<? extends Enum<?>> enumType) {
    }

    private static final List<EnumConstraint> TARGETS = List.of(
            new EnumConstraint("incidents", "incident_type", "incidents_incident_type_check", IncidentType.class),
            new EnumConstraint("notifications", "notification_type", "notifications_notification_type_check", NotificationType.class),
            new EnumConstraint("trip_status_logs", "status", "trip_status_logs_status_check", TripLogStatus.class)
    );

    private final JdbcTemplate jdbcTemplate;

    public EnumCheckConstraintSync(ObjectProvider<JdbcTemplate> jdbcTemplateProvider) {
        this.jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    }

    @Override
    public void run(String... args) {
        if (jdbcTemplate == null) {
            return;
        }
        Boolean isPostgres = jdbcTemplate.execute((ConnectionCallback<Boolean>) conn ->
                "PostgreSQL".equalsIgnoreCase(conn.getMetaData().getDatabaseProductName()));
        if (!Boolean.TRUE.equals(isPostgres)) {
            return;
        }
        for (EnumConstraint target : TARGETS) {
            syncConstraint(target);
        }
    }

    private void syncConstraint(EnumConstraint target) {
        Integer tableExists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = current_schema() AND table_name = ?",
                Integer.class, target.table());
        if (tableExists == null || tableExists == 0) {
            return;
        }
        String allowedValues = Arrays.stream(target.enumType().getEnumConstants())
                .map(e -> "'" + e.name() + "'")
                .collect(Collectors.joining(", "));
        String desiredClause = target.column() + " IN (" + allowedValues + ")";

        jdbcTemplate.execute("ALTER TABLE " + target.table() + " DROP CONSTRAINT IF EXISTS " + target.constraintName());
        jdbcTemplate.execute("ALTER TABLE " + target.table() + " ADD CONSTRAINT " + target.constraintName()
                + " CHECK (" + desiredClause + ")");
        log.debug("Đã đồng bộ CHECK constraint {} trên bảng {}", target.constraintName(), target.table());
    }
}
