package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.response.HorseDocumentsResponse;
import umastar.dto.response.LegalDocumentResponse;
import umastar.dto.response.OrderDocumentChecklistResponse;
import umastar.entity.Horse;
import umastar.entity.LegalDocument;
import umastar.entity.OrderHorse;
import umastar.entity.TransportOrder;
import umastar.entity.User;
import umastar.enums.ApprovalStatus;
import umastar.enums.DocType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Chuyển đổi Entity → DTO cho giấy tờ pháp lý và dựng checklist theo ngựa. */
@Component
public class LegalDocumentMapper {

    private static final Comparator<LegalDocument> BY_TYPE = Comparator
            .comparing(LegalDocument::getDocType)
            .thenComparing(d -> d.getDocTypeOther() == null ? "" : d.getDocTypeOther());

    public LegalDocumentResponse toLegalDocumentResponse(LegalDocument document) {
        return new LegalDocumentResponse(
                document.getId(),
                document.getDocType(),
                document.getDocTypeOther(),
                document.getApprovalStatus(),
                document.getDocNumber(),
                document.getFileUrl(),
                document.getIssueDate(),
                document.getExpiryDate(),
                document.getAgency(),
                document.getAgencyRefNo(),
                document.getRejectReason(),
                nameOf(document.getUploadedBy()),
                nameOf(document.getVerifiedBy()),
                document.getSubmittedAt(),
                document.getApprovedAt(),
                document.getCreatedAt(),
                document.getUpdatedAt()
        );
    }

    /**
     * Gom giấy tờ theo ngựa: mọi ngựa của đơn đều có mặt (kể cả ngựa chưa có giấy tờ nào) theo thứ tự trong đơn; giấy tờ của
     * một con ngựa không còn nằm trong đơn (không nên xảy ra) vẫn được hiển thị ở cuối thay vì bị bỏ sót.
     */
    public OrderDocumentChecklistResponse toChecklist(TransportOrder order, List<LegalDocument> documents) {
        Map<UUID, Horse> horses = new LinkedHashMap<>();
        for (OrderHorse orderHorse : order.getOrderHorses()) {
            horses.put(orderHorse.getHorse().getId(), orderHorse.getHorse());
        }
        Map<UUID, List<LegalDocument>> byHorse = new LinkedHashMap<>();
        for (UUID horseId : horses.keySet()) {
            byHorse.put(horseId, new ArrayList<>());
        }
        for (LegalDocument document : documents) {
            Horse horse = document.getHorse();
            horses.putIfAbsent(horse.getId(), horse);
            byHorse.computeIfAbsent(horse.getId(), id -> new ArrayList<>()).add(document);
        }

        List<HorseDocumentsResponse> horseResponses = new ArrayList<>();
        int total = 0;
        int approved = 0;
        int missing = 0;
        int rejected = 0;
        for (Map.Entry<UUID, List<LegalDocument>> entry : byHorse.entrySet()) {
            List<LegalDocument> horseDocuments = entry.getValue().stream().sorted(BY_TYPE).toList();
            int horseApproved = count(horseDocuments, ApprovalStatus.APPROVED);
            total += horseDocuments.size();
            approved += horseApproved;
            missing += count(horseDocuments, ApprovalStatus.MISSING);
            rejected += count(horseDocuments, ApprovalStatus.REJECTED);

            Horse horse = horses.get(entry.getKey());
            List<DocType> missingTypes = horseDocuments.stream()
                    .filter(d -> d.getApprovalStatus() == ApprovalStatus.MISSING)
                    .map(LegalDocument::getDocType)
                    .toList();
            horseResponses.add(new HorseDocumentsResponse(
                    horse.getId(), horse.getName(), horse.getMicrochipNo(),
                    horseDocuments.size(), horseApproved, horseApproved == horseDocuments.size(), missingTypes,
                    horseDocuments.stream().map(this::toLegalDocumentResponse).toList()));
        }
        return new OrderDocumentChecklistResponse(order.getId(), order.getOrderCode(), order.getStatus(),
                total, approved, missing, rejected, approved == total, horseResponses);
    }

    private static int count(List<LegalDocument> documents, ApprovalStatus status) {
        return (int) documents.stream().filter(d -> d.getApprovalStatus() == status).count();
    }

    private static String nameOf(User user) {
        return user == null ? null : user.getFullName();
    }
}
