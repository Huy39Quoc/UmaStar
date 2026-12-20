package umastar.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import umastar.entity.Trip;
import umastar.enums.TripStatus;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

public interface TripRepository extends JpaRepository<Trip, UUID> {

    /** Phương tiện đã từng được gán cho bất kỳ chuyến nào chưa (mọi trạng thái, kể cả đã hủy hoặc đã giao). */
    boolean existsByVehicleId(UUID vehicleId);

    /** Các chuyến của một đơn ở trạng thái chỉ định (kèm danh sách phân công để thông báo khi đơn gốc bị hủy). */
    @EntityGraph(attributePaths = {"assignments", "assignments.user"})
    List<Trip> findByOrderIdAndStatus(UUID orderId, TripStatus status);

    /** Chuyến kèm đơn, Coordinator phụ trách đơn, Customer, phương tiện, người lập kế hoạch và phân công để xử lý/dựng response không phát sinh thêm truy vấn. */
    @EntityGraph(attributePaths = {"order", "order.coordinator", "order.customer", "order.customer.user",
            "vehicle", "plannedBy", "assignments", "assignments.user", "assignments.assignedBy"})
    Optional<Trip> findWithDetailsById(UUID id);

    /**
     * Ghi vị trí mới nhất của chuyến bằng một câu UPDATE trực tiếp, cố ý không qua entity: cập nhật GPS diễn ra liên tục và không được
     * làm tăng {@code version} của chuyến, nếu không sẽ gây xung đột (409) với các thao tác quan trọng cùng lúc như báo mốc lộ trình.
     * Vì bỏ qua persistence context, entity đã nạp trong cùng transaction sẽ không thấy giá trị mới.
     */
    @Modifying
    @Query("update Trip t set t.currentLat = :lat, t.currentLng = :lng, t.lastLocationAt = :at where t.id = :id")
    int updateLocation(@Param("id") UUID id, @Param("lat") double lat, @Param("lng") double lng, @Param("at") Instant at);

    /** Các chuyến mà người dùng được phân công (mọi vai trò, mọi trạng thái), kèm đơn và phương tiện; phân trang theo {@code pageable}. */
    @Query(value = "select t from Trip t join fetch t.order join fetch t.vehicle "
            + "where exists (select 1 from TripAssignment a where a.trip = t and a.user.id = :userId)",
            countQuery = "select count(t) from Trip t "
                    + "where exists (select 1 from TripAssignment a where a.trip = t and a.user.id = :userId)")
    Page<Trip> findAssignedToUser(@Param("userId") UUID userId, Pageable pageable);

    /** Như {@link #findAssignedToUser} nhưng chỉ lấy chuyến ở trạng thái {@code status}. */
    @Query(value = "select t from Trip t join fetch t.order join fetch t.vehicle "
            + "where t.status = :status and exists (select 1 from TripAssignment a where a.trip = t and a.user.id = :userId)",
            countQuery = "select count(t) from Trip t "
                    + "where t.status = :status and exists (select 1 from TripAssignment a where a.trip = t and a.user.id = :userId)")
    Page<Trip> findAssignedToUserAndStatus(@Param("userId") UUID userId, @Param("status") TripStatus status, Pageable pageable);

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

    /** Mọi chuyến của một đơn theo thứ tự chặng, kèm phương tiện và người được phân công (điểm dừng nạp lười theo từng chuyến). */
    @EntityGraph(attributePaths = {"vehicle", "assignments", "assignments.user"})
    List<Trip> findByOrderIdOrderBySequenceNoAsc(UUID orderId);

    /**
     * Khóa dòng chuyến (SELECT ... FOR UPDATE) cho tới hết giao dịch. Dùng khi đề xuất đổi lộ trình để hai Coordinator cùng lúc
     * không cùng thấy "chưa có yêu cầu chờ duyệt" và tạo hai yêu cầu cho một chuyến.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Trip t where t.id = :id")
    Optional<Trip> lockById(@Param("id") UUID id);

    /** Các chuyến ở một trong {@code statuses} (thường DEPARTED/IN_TRANSIT), kèm đơn, Coordinator, khách hàng và phương tiện; điểm dừng nạp lười. */
    @EntityGraph(attributePaths = {"order", "order.coordinator", "order.customer", "order.customer.user", "vehicle"})
    @Query("select t from Trip t where t.status in :statuses")
    List<Trip> findByStatuses(@Param("statuses") Collection<TripStatus> statuses);
}
