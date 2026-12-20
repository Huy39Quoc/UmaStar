package umastar.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import umastar.entity.RouteChangeRequest;
import umastar.enums.ChangeRequestStatus;

import java.util.Optional;
import java.util.UUID;

/** Yêu cầu đổi lộ trình khẩn cấp phát sinh từ sự cố. */
public interface RouteChangeRequestRepository extends JpaRepository<RouteChangeRequest, UUID>, JpaSpecificationExecutor<RouteChangeRequest> {

    /** Chuyến đã có yêu cầu ở trạng thái {@code status} chưa (dùng để chỉ cho phép một yêu cầu PENDING mỗi chuyến). */
    boolean existsByTripIdAndStatus(UUID tripId, ChangeRequestStatus status);

    /** Danh sách có lọc: nạp sẵn chuyến, đơn, sự cố và người đề xuất/duyệt. */
    @Override
    @EntityGraph(attributePaths = {"trip", "trip.order", "incident", "requestedBy", "approvedBy"})
    Page<RouteChangeRequest> findAll(Specification<RouteChangeRequest> spec, Pageable pageable);

    /**
     * Khóa dòng yêu cầu (SELECT ... FOR UPDATE) cho tới hết giao dịch để hai Manager cùng lúc duyệt/từ chối một yêu cầu không ghi
     * đè lên nhau (chỉ người đến sau thấy yêu cầu đã được xử lý).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RouteChangeRequest r where r.id = :id")
    Optional<RouteChangeRequest> lockById(@Param("id") UUID id);
}
