package umastar.dto.response;

import umastar.enums.ApprovalStatus;
import umastar.enums.DocType;
import umastar.enums.IssuingAgency;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Một giấy tờ pháp lý của một ngựa trong đơn. Các trường thông tin giấy tờ, cơ quan, người tải lên/xác minh và thời điểm
 * là null cho tới khi giấy tờ đi qua bước tương ứng (giấy tờ {@code MISSING} chưa có gì ngoài loại giấy tờ).
 * Chỉ trả tên người tải lên/xác minh (không trả email) vì khách hàng cũng xem được.
 */
public record LegalDocumentResponse(
        UUID id,
        DocType docType,
        String docTypeOther,
        ApprovalStatus approvalStatus,
        String docNumber,
        String fileUrl,
        LocalDate issueDate,
        LocalDate expiryDate,
        IssuingAgency agency,
        String agencyRefNo,
        String rejectReason,
        String uploadedByName,
        String verifiedByName,
        Instant submittedAt,
        Instant approvedAt,
        Instant createdAt,
        Instant updatedAt) {
}
