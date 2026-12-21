package umastar.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import umastar.entity.Handover;

import java.util.Optional;
import java.util.UUID;
import java.time.Instant;
import java.util.List;

/** Biên bản bàn giao của chuyến (mỗi chuyến tối đa một biên bản). */
public interface HandoverRepository extends JpaRepository<Handover, UUID> {

    boolean existsByTripId(UUID tripId);

    /** Đơn còn biên bản nào khách chưa xác nhận không (đơn chỉ hoàn tất khi mọi biên bản đã được xác nhận). */
    boolean existsByOrderIdAndConfirmedByCustomerFalse(UUID orderId);

    /** Biên bản của một chuyến, kèm chuyến, đơn và người bàn giao. */
    @EntityGraph(attributePaths = {"trip", "order", "handedOverBy"})
    Optional<Handover> findByTripId(UUID tripId);

    /**
     * Khóa dòng biên bản (SELECT ... FOR UPDATE) cho tới hết giao dịch để hai lần xác nhận cùng lúc không ghi đè đánh giá của nhau
     * (chỉ lần đến sau thấy biên bản đã được xác nhận).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from Handover h where h.id = :id")
    Optional<Handover> lockById(@Param("id") UUID id);

    /** Mã các biên bản khách chưa xác nhận mà đã bàn giao trước {@code cutoff} (đến hạn tự xác nhận). */
    @Query("select h.id from Handover h where h.confirmedByCustomer = false and h.handedOverAt < :cutoff")
    List<UUID> findUnconfirmedHandedOverBefore(@Param("cutoff") Instant cutoff);
}
