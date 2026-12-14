package umastar.dto.response;

import umastar.enums.DocType;

import java.util.List;
import java.util.UUID;

/**
 * Checklist giấy tờ của một con ngựa trong đơn. {@code missingDocTypes} là các loại giấy tờ còn {@code MISSING} (chưa nộp lần nào);
 * giấy tờ bị từ chối vẫn nằm trong {@code documents} với {@code approvalStatus = REJECTED} và {@code rejectReason}.
 * {@code complete} là {@code true} khi mọi giấy tờ đã được duyệt (hoặc ngựa không cần giấy tờ nào).
 */
public record HorseDocumentsResponse(
        UUID horseId,
        String horseName,
        String microchipNo,
        int totalCount,
        int approvedCount,
        boolean complete,
        List<DocType> missingDocTypes,
        List<LegalDocumentResponse> documents) {
}
