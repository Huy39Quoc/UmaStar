package umastar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import umastar.entity.Incident;
import umastar.enums.IncidentStatus;
import umastar.enums.IncidentType;

import java.time.Instant;
import java.util.Collection;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;

public interface IncidentRepository extends JpaRepository<Incident, UUID> {

    /**
     * Chuyến đã có sự cố/cảnh báo loại {@code type} đang ở một trong các trạng thái {@code activeStatuses} (chưa xử lý xong),
     * hoặc vừa được báo từ {@code since} trở lại đây chưa. Dùng để không phát lại cảnh báo tự động.
     */
    @Query("select count(i) > 0 from Incident i where i.trip.id = :tripId and i.incidentType = :type "
            + "and (i.status in :activeStatuses or i.reportedAt >= :since)")
    boolean existsActiveOrRecent(@Param("tripId") UUID tripId,
                                 @Param("type") IncidentType type,
                                 @Param("activeStatuses") Collection<IncidentStatus> activeStatuses,
                                 @Param("since") Instant since);

    /** Sự cố/cảnh báo của chuyến đang ở một trong các trạng thái {@code statuses}, mới nhất trước, kèm ngựa liên quan. */
    @EntityGraph(attributePaths = "horse")
    List<Incident> findByTripIdAndStatusInOrderByReportedAtDesc(UUID tripId, Collection<IncidentStatus> statuses);
}
