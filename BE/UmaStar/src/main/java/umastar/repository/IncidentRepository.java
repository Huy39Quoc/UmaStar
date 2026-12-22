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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

public interface IncidentRepository extends JpaRepository<Incident, UUID>, JpaSpecificationExecutor<Incident> {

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

    /** Danh sách có lọc: nạp sẵn chuyến, đơn, ngựa và người báo/xử lý để dựng response không phát sinh thêm truy vấn. */
    @Override
    @EntityGraph(attributePaths = {"trip", "trip.order", "horse", "reportedBy", "resolvedBy"})
    Page<Incident> findAll(Specification<Incident> spec, Pageable pageable);

    /** Chi tiết một sự cố kèm chuyến, đơn (Coordinator, Customer) để kiểm tra quyền và thông báo. */
    @EntityGraph(attributePaths = {"trip", "trip.order", "trip.order.coordinator", "trip.order.customer",
            "trip.order.customer.user", "horse", "reportedBy", "resolvedBy"})
    Optional<Incident> findWithDetailsById(UUID id);

    /**
     * Khóa dòng sự cố (SELECT ... FOR UPDATE, không join) cho tới hết giao dịch để hai người đổi trạng thái cùng lúc không cùng đọc một
     * trạng thái cũ rồi ghi đè nhau; người đến sau sẽ thấy trạng thái mới và bị máy trạng thái từ chối.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Incident i where i.id = :id")
    Optional<Incident> lockById(@Param("id") UUID id);
}
