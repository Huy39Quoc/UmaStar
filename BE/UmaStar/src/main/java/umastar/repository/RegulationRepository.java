package umastar.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import umastar.entity.Regulation;

import java.util.Optional;
import java.util.UUID;

/** Cả hai truy vấn đều nạp sẵn quốc gia, thành phố và người cập nhật để trả response không phát sinh N+1. */
public interface RegulationRepository extends JpaRepository<Regulation, UUID>, JpaSpecificationExecutor<Regulation> {

    @Override
    @EntityGraph(attributePaths = {"country", "city", "updatedBy"})
    Optional<Regulation> findById(UUID id);

    @Override
    @EntityGraph(attributePaths = {"country", "city", "updatedBy"})
    Page<Regulation> findAll(Specification<Regulation> spec, Pageable pageable);
}
