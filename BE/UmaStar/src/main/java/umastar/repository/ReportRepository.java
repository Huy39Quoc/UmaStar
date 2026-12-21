package umastar.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import umastar.entity.TransportOrder;
import umastar.enums.ChangeRequestStatus;
import umastar.enums.IncidentStatus;
import umastar.enums.OrderStatus;
import umastar.enums.Severity;
import umastar.enums.TripStatus;
import umastar.repository.projection.CompletedOrderRevenueRow;
import umastar.repository.projection.DeliveredOrderRow;
import umastar.repository.projection.DeliveredTripRow;
import umastar.repository.projection.OrderExtraCostRow;
import umastar.repository.projection.OrderStatusCount;
import umastar.repository.projection.TripStatusCount;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Truy vấn chỉ đọc phục vụ báo cáo quản lý (Flow 7). Chỉ trả về các dòng đã lọc theo khoảng thời gian bằng điều kiện của DB; việc
 * cộng dồn theo nhóm và theo loại tiền do service làm bằng {@code BigDecimal}. Khoảng thời gian là nửa mở {@code [from, to)}.
 */
public interface ReportRepository extends Repository<TransportOrder, UUID> {

    /**
     * Đơn ở trạng thái {@code status} có lần khách xác nhận bàn giao muộn nhất nằm trong {@code [from, to)} (thời điểm đơn hoàn tất).
     */
    @Query("""
            select new umastar.repository.projection.CompletedOrderRevenueRow(
                o.id, c.id, c.organizationName, o.transportType, o.currency, o.quotedPrice, max(h.confirmedAt))
            from Handover h join h.order o join o.customer c
            where o.status = :status and h.confirmedByCustomer = true
            group by o.id, c.id, c.organizationName, o.transportType, o.currency, o.quotedPrice
            having max(h.confirmedAt) >= :from and max(h.confirmedAt) < :to
            """)
    List<CompletedOrderRevenueRow> findCompletedOrders(@Param("status") OrderStatus status,
                                                       @Param("from") Instant from,
                                                       @Param("to") Instant to);

    /** Đơn ở một trong các trạng thái {@code statuses} có lần bàn giao muộn nhất nằm trong {@code [from, to)} (thời điểm đơn được giao xong). */
    @Query("""
            select new umastar.repository.projection.DeliveredOrderRow(
                o.id, o.orderCode, o.currency, o.quotedPrice, o.actualCost, max(h.handedOverAt))
            from Handover h join h.order o
            where o.status in :statuses
            group by o.id, o.orderCode, o.currency, o.quotedPrice, o.actualCost
            having max(h.handedOverAt) >= :from and max(h.handedOverAt) < :to
            """)
    List<DeliveredOrderRow> findDeliveredOrders(@Param("statuses") Collection<OrderStatus> statuses,
                                                @Param("from") Instant from,
                                                @Param("to") Instant to);

    /** Tổng chi phí phát sinh của các yêu cầu đổi lộ trình ở trạng thái {@code status}, gộp theo đơn. */
    @Query("""
            select new umastar.repository.projection.OrderExtraCostRow(t.order.id, sum(r.extraCost))
            from RouteChangeRequest r join r.trip t
            where r.status = :status and t.order.id in :orderIds
            group by t.order.id
            """)
    List<OrderExtraCostRow> sumExtraCostByOrder(@Param("status") ChangeRequestStatus status,
                                                @Param("orderIds") Collection<UUID> orderIds);

    /** Chuyến ở trạng thái {@code status} có giờ kết thúc thực tế nằm trong {@code [from, to)}. */
    @Query("""
            select new umastar.repository.projection.DeliveredTripRow(t.id, o.transportType, t.plannedEnd, t.actualEnd)
            from Trip t join t.order o
            where t.status = :status and t.actualEnd >= :from and t.actualEnd < :to
            """)
    List<DeliveredTripRow> findTripsEndedBetween(@Param("status") TripStatus status,
                                                 @Param("from") Instant from,
                                                 @Param("to") Instant to);

    @Query("select new umastar.repository.projection.OrderStatusCount(o.status, count(o)) from TransportOrder o group by o.status")
    List<OrderStatusCount> countOrdersByStatus();

    @Query("select new umastar.repository.projection.TripStatusCount(t.status, count(t)) from Trip t group by t.status")
    List<TripStatusCount> countTripsByStatus();

    @Query("select count(i) from Incident i where i.status in :statuses")
    long countIncidentsByStatus(@Param("statuses") Collection<IncidentStatus> statuses);

    @Query("select count(i) from Incident i where i.status in :statuses and i.severity in :severities")
    long countIncidentsByStatusAndSeverity(@Param("statuses") Collection<IncidentStatus> statuses,
                                           @Param("severities") Collection<Severity> severities);

    @Query("select count(r) from RouteChangeRequest r where r.status = :status")
    long countRouteChanges(@Param("status") ChangeRequestStatus status);
}
