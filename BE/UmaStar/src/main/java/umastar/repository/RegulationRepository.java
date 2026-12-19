package umastar.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import umastar.entity.Regulation;

import java.time.LocalDate;
import java.util.List;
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

    /**
     * Quy định đang áp dụng cho điểm đến: còn hiệu lực ({@code active}), đã đến ngày hiệu lực (nếu có), thuộc quốc gia đến và
     * hoặc áp dụng toàn quốc ({@code city} null) hoặc đúng thành phố đến.
     */
    @EntityGraph(attributePaths = "requiredDocTypes")
    @Query("select r from Regulation r where r.country.id = :countryId and r.active = true "
            + "and (r.city is null or r.city.id = :cityId) "
            + "and (r.effectiveDate is null or r.effectiveDate <= :today)")
    List<Regulation> findApplicableRegulations(@Param("countryId") UUID countryId,
                                               @Param("cityId") UUID cityId,
                                               @Param("today") LocalDate today);
}
