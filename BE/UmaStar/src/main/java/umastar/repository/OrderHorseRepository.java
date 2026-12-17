package umastar.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import umastar.entity.OrderHorse;
import umastar.enums.OrderStatus;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Truy vấn trung gian giữa đơn vận chuyển và ngựa đua. */
public interface OrderHorseRepository extends JpaRepository<OrderHorse, UUID> {

    /** Ngựa có nằm trong đơn nào đang ở một trong các trạng thái đã cho không. */
    @Query("select count(oh) > 0 from OrderHorse oh where oh.horse.id = :horseId and oh.order.status in :statuses")
    boolean existsByHorseIdAndOrderStatusIn(@Param("horseId") UUID horseId,
                                            @Param("statuses") Collection<OrderStatus> statuses);

    /** Các ngựa của một đơn kèm thông tin ngựa (không phát sinh truy vấn thêm cho từng con). */
    @EntityGraph(attributePaths = "horse")
    List<OrderHorse> findByOrderId(UUID orderId);

    /** Số ngựa của từng đơn trong danh sách {@code orderIds}; đơn không có ngựa không xuất hiện trong kết quả. */
    @Query("select oh.order.id as orderId, count(oh) as horseCount from OrderHorse oh "
            + "where oh.order.id in :orderIds group by oh.order.id")
    List<OrderHorseCount> countHorsesByOrderIds(@Param("orderIds") Collection<UUID> orderIds);

    /** Kết quả gom nhóm của {@link #countHorsesByOrderIds}. */
    interface OrderHorseCount {
        UUID getOrderId();

        long getHorseCount();
    }

    /** Ngựa đã từng nằm trong bất kỳ đơn nào chưa (mọi trạng thái). */
    boolean existsByHorseId(UUID horseId);

    /** Tìm các ngựa đang nằm trong đơn hoạt động có khoảng thời gian trùng với [start, end]. */
    @Query("select distinct oh.horse.id from OrderHorse oh "
            + "where oh.horse.id in :horseIds "
            + "and oh.order.status in :activeStatuses "
            + "and oh.order.requestedDeparture <= :end "
            + "and coalesce(oh.order.requestedArrival, oh.order.requestedDeparture) >= :start")
    List<UUID> findHorseIdsWithOverlappingOrders(@Param("horseIds") Collection<UUID> horseIds,
                                                 @Param("activeStatuses") Collection<OrderStatus> activeStatuses,
                                                 @Param("start") Instant start,
                                                 @Param("end") Instant end);

    /**
     * Như {@link #findHorseIdsWithOverlappingOrders} nhưng bỏ qua đơn {@code excludeOrderId}; dùng khi sửa đơn để ngựa của
     * chính đơn đang sửa không bị tính là trùng lịch với bản thân nó.
     */
    @Query("select distinct oh.horse.id from OrderHorse oh "
            + "where oh.horse.id in :horseIds "
            + "and oh.order.id <> :excludeOrderId "
            + "and oh.order.status in :activeStatuses "
            + "and oh.order.requestedDeparture <= :end "
            + "and coalesce(oh.order.requestedArrival, oh.order.requestedDeparture) >= :start")
    List<UUID> findHorseIdsWithOverlappingOrdersExcluding(@Param("horseIds") Collection<UUID> horseIds,
                                                          @Param("excludeOrderId") UUID excludeOrderId,
                                                          @Param("activeStatuses") Collection<OrderStatus> activeStatuses,
                                                          @Param("start") Instant start,
                                                          @Param("end") Instant end);
}
