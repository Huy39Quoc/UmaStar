package umastar.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import umastar.entity.TransportOrder;

import java.util.Optional;
import java.util.UUID;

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
}
