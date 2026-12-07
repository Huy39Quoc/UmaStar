package umastar.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import umastar.entity.LegalDocument;

import java.util.List;
import java.util.UUID;

public interface LegalDocumentRepository extends JpaRepository<LegalDocument, UUID> {

    /** Toàn bộ giấy tờ của một đơn (mọi ngựa, mọi loại), nạp sẵn ngựa và người tải lên/xác minh để dựng response không phát sinh thêm truy vấn. */
    @EntityGraph(attributePaths = {"horse", "uploadedBy", "verifiedBy"})
    List<LegalDocument> findByOrderId(UUID orderId);
}
