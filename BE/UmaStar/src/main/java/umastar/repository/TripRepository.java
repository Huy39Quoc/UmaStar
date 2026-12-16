package umastar.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import umastar.entity.Trip;
import umastar.enums.TripStatus;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TripRepository extends JpaRepository<Trip, UUID> {

    /** Phương tiện đã từng được gán cho bất kỳ chuyến nào chưa (mọi trạng thái, kể cả đã hủy hoặc đã giao). */
    boolean existsByVehicleId(UUID vehicleId);

    /** Các chuyến của một đơn ở trạng thái chỉ định (kèm danh sách phân công để thông báo khi đơn gốc bị hủy). */
    @EntityGraph(attributePaths = {"assignments", "assignments.user"})
    List<Trip> findByOrderIdAndStatus(UUID orderId, TripStatus status);

    /** Chuyến kèm đơn, Coordinator phụ trách đơn, phương tiện, người lập kế hoạch và phân công để xử lý/dựng response không phát sinh thêm truy vấn. */
    @EntityGraph(attributePaths = {"order", "order.coordinator", "vehicle", "plannedBy", "assignments", "assignments.user", "assignments.assignedBy"})
    Optional<Trip> findWithDetailsById(UUID id);

    /** Số thứ tự lớn nhất đang dùng trong đơn (kể cả chuyến đã hủy để số thứ tự không bao giờ bị dùng lại); 0 nếu đơn chưa có chuyến. */
    @Query("select coalesce(max(t.sequenceNo), 0) from Trip t where t.order.id = :orderId")
    int findMaxSequenceNoByOrderId(@Param("orderId") UUID orderId);

    /** Phương tiện đã có chuyến ở một trong các trạng thái đã cho trùng khoảng [start, end] (kể cả chạm mốc) chưa. */
    @Query("select count(t) > 0 from Trip t where t.vehicle.id = :vehicleId and t.status in :statuses "
            + "and t.plannedStart <= :end and t.plannedEnd >= :start")
    boolean existsVehicleTripOverlapping(@Param("vehicleId") UUID vehicleId,
                                         @Param("statuses") Collection<TripStatus> statuses,
                                         @Param("start") Instant start,
                                         @Param("end") Instant end);

    /** Như {@link #existsVehicleTripOverlapping} nhưng bỏ qua chuyến {@code excludeTripId}; dùng khi sửa chuyến để không tính trùng với chính nó. */
    @Query("select count(t) > 0 from Trip t where t.vehicle.id = :vehicleId and t.id <> :excludeTripId and t.status in :statuses "
            + "and t.plannedStart <= :end and t.plannedEnd >= :start")
    boolean existsVehicleTripOverlappingExcluding(@Param("vehicleId") UUID vehicleId,
                                                  @Param("excludeTripId") UUID excludeTripId,
                                                  @Param("statuses") Collection<TripStatus> statuses,
                                                  @Param("start") Instant start,
                                                  @Param("end") Instant end);
}
