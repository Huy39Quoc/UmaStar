package umastar.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import umastar.entity.Horse;

import java.util.Optional;
import java.util.UUID;

public interface HorseRepository extends JpaRepository<Horse, UUID>, JpaSpecificationExecutor<Horse> {

    /** Ngựa kèm chủ sở hữu (để dựng response không phát sinh thêm truy vấn). */
    @EntityGraph(attributePaths = "customer")
    Optional<Horse> findWithCustomerById(UUID id);

    /** Danh sách có lọc: nạp sẵn chủ sở hữu để tránh N+1. */
    @Override
    @EntityGraph(attributePaths = "customer")
    Page<Horse> findAll(Specification<Horse> spec, Pageable pageable);

    /** Số microchip đã được dùng chưa. */
    boolean existsByMicrochipNo(String microchipNo);

    /** Như trên nhưng bỏ qua chính con ngựa đang sửa. */
    boolean existsByMicrochipNoAndIdNot(String microchipNo, UUID id);
}
