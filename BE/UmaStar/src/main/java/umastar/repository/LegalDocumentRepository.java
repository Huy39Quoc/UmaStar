package umastar.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import umastar.entity.LegalDocument;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LegalDocumentRepository extends JpaRepository<LegalDocument, UUID> {

    /** Toàn bộ giấy tờ của một đơn (mọi ngựa, mọi loại), nạp sẵn ngựa và người tải lên/xác minh để dựng response không phát sinh thêm truy vấn. */
    @EntityGraph(attributePaths = {"horse", "uploadedBy", "verifiedBy"})
    List<LegalDocument> findByOrderId(UUID orderId);

    /** Một giấy tờ kèm đơn (khách hàng, Specialist phụ trách), ngựa và người tải lên/xác minh để xử lý mà không phát sinh thêm truy vấn. */
    @EntityGraph(attributePaths = {"order", "order.customer", "order.specialist", "horse", "uploadedBy", "verifiedBy"})
    Optional<LegalDocument> findWithOrderById(UUID id);
}
