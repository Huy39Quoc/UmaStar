package umastar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import umastar.entity.TripLocationLog;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface TripLocationLogRepository extends JpaRepository<TripLocationLog, UUID> {

    /** Điểm đã lưu gần nhất của chuyến. */
    Optional<TripLocationLog> findFirstByTripIdOrderByRecordedAtDesc(UUID tripId);

    /** Các điểm đã lưu của chuyến từ {@code since} trở đi, cũ nhất trước. */
    List<TripLocationLog> findByTripIdAndRecordedAtGreaterThanEqualOrderByRecordedAtAsc(UUID tripId, Instant since);

    /** Các điểm đã lưu mới nhất của chuyến (mới nhất trước), giới hạn theo {@code pageable}; dùng để vẽ hành trình mà không tải quá nhiều điểm. */
    List<TripLocationLog> findByTripIdOrderByRecordedAtDesc(UUID tripId, Pageable pageable);
}
