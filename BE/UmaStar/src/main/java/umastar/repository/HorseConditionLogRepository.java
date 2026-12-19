package umastar.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import umastar.entity.HorseConditionLog;

import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

/** Nhật ký sức khỏe ngựa trên chuyến. */
public interface HorseConditionLogRepository extends JpaRepository<HorseConditionLog, UUID>, JpaSpecificationExecutor<HorseConditionLog> {

    /**
     * Danh sách có lọc: nạp sẵn ngựa và người ghi để tránh N+1. Danh sách ảnh (collection) cố ý không nạp ở đây vì sẽ làm phân
     * trang chạy trong bộ nhớ; ảnh được nạp theo lô nhờ {@code @BatchSize} trên entity.
     */
    @Override
    @EntityGraph(attributePaths = {"horse", "recordedBy"})
    Page<HorseConditionLog> findAll(Specification<HorseConditionLog> spec, Pageable pageable);

    /** Bản ghi mới nhất của từng con ngựa trên chuyến (tóm tắt sức khỏe hiện tại), kèm ngựa và người ghi; phân giải đồng hạng bằng id. */
    @EntityGraph(attributePaths = {"horse", "recordedBy"})
    @Query("select l from HorseConditionLog l where l.trip.id = :tripId and not exists ("
            + "select 1 from HorseConditionLog l2 where l2.trip = l.trip and l2.horse = l.horse "
            + "and (l2.recordedAt > l.recordedAt or (l2.recordedAt = l.recordedAt and l2.id > l.id))) "
            + "order by l.horse.name")
    List<HorseConditionLog> findLatestPerHorse(@Param("tripId") UUID tripId);
}
