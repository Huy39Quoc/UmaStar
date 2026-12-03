package umastar.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import umastar.entity.Customer;

import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID>, JpaSpecificationExecutor<Customer> {

    /** Chi tiết một khách hàng theo ID (kèm tài khoản và quốc gia để không phát sinh N+1). */
    @Override
    @EntityGraph(attributePaths = {"user", "country"})
    Optional<Customer> findById(UUID id);

    /** Hồ sơ khách hàng của một tài khoản (kèm tài khoản và quốc gia để dựng response không phát sinh thêm truy vấn). */
    @EntityGraph(attributePaths = {"user", "country"})
    Optional<Customer> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);

    /** Danh sách có lọc: nạp sẵn tài khoản và quốc gia để tránh N+1 khi dựng response. */
    @Override
    @EntityGraph(attributePaths = {"user", "country"})
    Page<Customer> findAll(Specification<Customer> spec, Pageable pageable);
}
