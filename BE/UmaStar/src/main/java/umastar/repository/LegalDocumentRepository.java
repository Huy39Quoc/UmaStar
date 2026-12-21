package umastar.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import umastar.entity.LegalDocument;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import umastar.enums.ApprovalStatus;
import umastar.enums.OrderStatus;
import java.time.LocalDate;
import java.util.Collection;

public interface LegalDocumentRepository extends JpaRepository<LegalDocument, UUID> {

    /** Toàn bộ giấy tờ của một đơn (mọi ngựa, mọi loại), nạp sẵn ngựa và người tải lên/xác minh để dựng response không phát sinh thêm truy vấn. */
    @EntityGraph(attributePaths = {"horse", "uploadedBy", "verifiedBy"})
    List<LegalDocument> findByOrderId(UUID orderId);

    /** Một giấy tờ kèm đơn (khách hàng, Specialist phụ trách), ngựa và người tải lên/xác minh để xử lý mà không phát sinh thêm truy vấn. */
    @EntityGraph(attributePaths = {"order", "order.customer", "order.specialist", "horse", "uploadedBy", "verifiedBy"})
    Optional<LegalDocument> findWithOrderById(UUID id);

    /**
     * Giấy tờ có hạn trong {@code [from, to]} của các đơn đang ở một trong {@code orderStatuses} và đã nộp hoặc được duyệt
     * ({@code approvalStatuses}), kèm đơn, khách hàng và ngựa để dựng nhắc nhở mà không phát sinh thêm truy vấn.
     */
    @EntityGraph(attributePaths = {"order", "order.customer", "order.customer.user", "order.specialist", "horse"})
    @Query("select d from LegalDocument d where d.expiryDate between :from and :to "
            + "and d.approvalStatus in :approvalStatuses and d.order.status in :orderStatuses")
    List<LegalDocument> findExpiringBetween(@Param("from") LocalDate from,
                                            @Param("to") LocalDate to,
                                            @Param("approvalStatuses") Collection<ApprovalStatus> approvalStatuses,
                                            @Param("orderStatuses") Collection<OrderStatus> orderStatuses);
}
