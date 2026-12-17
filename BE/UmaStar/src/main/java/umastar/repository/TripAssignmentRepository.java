package umastar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import umastar.entity.TripAssignment;
import umastar.enums.TripStatus;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface TripAssignmentRepository extends JpaRepository<TripAssignment, UUID> {

    /** Phân công của người dùng trên các chuyến đã cho (một truy vấn cho cả trang danh sách). */
    List<TripAssignment> findByUserIdAndTripIdIn(UUID userId, Collection<UUID> tripIds);

    /**
     * Người dùng đã được phân công (bất kỳ vai trò nào) vào một chuyến khác ở một trong các trạng thái đã cho mà trùng khoảng
     * [start, end] (kể cả chạm mốc) chưa. Chuyến {@code excludeTripId} (chính chuyến đang phân công) được bỏ qua.
     */
    @Query("select count(a) > 0 from TripAssignment a where a.user.id = :userId and a.trip.id <> :excludeTripId "
            + "and a.trip.status in :statuses and a.trip.plannedStart <= :end and a.trip.plannedEnd >= :start")
    boolean existsUserAssignmentOverlapping(@Param("userId") UUID userId,
                                            @Param("excludeTripId") UUID excludeTripId,
                                            @Param("statuses") Collection<TripStatus> statuses,
                                            @Param("start") Instant start,
                                            @Param("end") Instant end);
}
