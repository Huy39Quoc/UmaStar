package umastar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import umastar.entity.TripStatusLog;

import java.util.UUID;

/** Nhật ký các mốc trạng thái của chuyến (xuất phát, đến điểm dừng, thông quan, giao hàng). */
public interface TripStatusLogRepository extends JpaRepository<TripStatusLog, UUID> {
}
