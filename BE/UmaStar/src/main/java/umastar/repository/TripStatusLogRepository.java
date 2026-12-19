package umastar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import umastar.entity.TripStatusLog;

import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;

/** Nhật ký các mốc trạng thái của chuyến (xuất phát, đến điểm dừng, thông quan, giao hàng). */
public interface TripStatusLogRepository extends JpaRepository<TripStatusLog, UUID> {

    /** Toàn bộ nhật ký mốc của chuyến, cũ nhất trước, kèm điểm dừng và người báo. */
    @EntityGraph(attributePaths = {"stop", "reportedBy"})
    List<TripStatusLog> findByTripIdOrderByReportedAtAsc(UUID tripId);
}
