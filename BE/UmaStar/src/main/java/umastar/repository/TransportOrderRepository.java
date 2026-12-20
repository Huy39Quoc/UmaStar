package umastar.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import umastar.entity.TransportOrder;

import java.util.Optional;
import java.util.UUID;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import umastar.enums.OrderStatus;

public interface TransportOrderRepository extends JpaRepository<TransportOrder, UUID>, JpaSpecificationExecutor<TransportOrder> {

    /** Mã đơn đã được dùng chưa (dùng khi sinh mã mới để tránh trùng). */
    boolean existsByOrderCode(String orderCode);

    /**
     * Danh sách có lọc: nạp sẵn khách hàng và hai đầu tuyến để tránh N+1. Cố ý không nạp danh sách ngựa
     * (collection) vì sẽ làm phân trang phải thực hiện trong bộ nhớ; danh sách chỉ trả bản tóm tắt.
     */
    @Override
    @EntityGraph(attributePaths = {"customer", "originCountry", "originCity", "destCountry", "destCity"})
    Page<TransportOrder> findAll(Specification<TransportOrder> spec, Pageable pageable);

    /** Chi tiết một đơn: nạp sẵn khách hàng, hai đầu tuyến, các dòng ngựa và ngựa tương ứng. */
    @EntityGraph(attributePaths = {"customer", "originCountry", "originCity", "destCountry", "destCity",
            "specialist", "coordinator", "orderHorses", "orderHorses.horse"})
    Optional<TransportOrder> findWithDetailsById(UUID id);

    /**
     * Khóa dòng đơn (SELECT ... FOR UPDATE) cho tới hết giao dịch. Dùng khi duyệt giấy tờ để hai Specialist duyệt hai giấy tờ cuối
     * cùng cùng lúc không cùng thấy "vẫn còn giấy tờ chưa duyệt" và để đơn kẹt ở DOC_PROCESSING.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from TransportOrder o where o.id = :id")
    Optional<TransportOrder> lockById(@Param("id") UUID id);

    /** Đơn ở một trong {@code statuses} có giờ khởi hành mong muốn trong {@code [from, to]}, kèm khách hàng và Specialist phụ trách. */
    @EntityGraph(attributePaths = {"customer", "customer.user", "specialist"})
    List<TransportOrder> findByStatusInAndRequestedDepartureBetween(Collection<OrderStatus> statuses, Instant from, Instant to);

    /** Đơn ở trạng thái {@code status} được tạo trước {@code cutoff} (đơn chờ duyệt quá lâu). */
    List<TransportOrder> findByStatusAndCreatedAtBefore(OrderStatus status, Instant cutoff);
}
