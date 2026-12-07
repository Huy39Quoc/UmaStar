package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.response.OrderDocumentChecklistResponse;
import umastar.security.SecurityUtils;
import umastar.service.LegalDocumentService;

import java.util.UUID;

/** API giấy tờ pháp lý & kiểm dịch (Flow 2). Gốc {@code /api/v1} vì có cả API theo đơn ({@code /orders/{id}/documents}) lẫn theo giấy tờ ({@code /documents/{id}/...}). */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Legal Documents", description = "Giấy tờ pháp lý & kiểm dịch — [CUSTOMER: đơn của mình; TRANSPORT_SPECIALIST, LOGISTICS_MANAGER: mọi đơn]")
public class LegalDocumentController {

    private final LegalDocumentService legalDocumentService;

    public LegalDocumentController(LegalDocumentService legalDocumentService) {
        this.legalDocumentService = legalDocumentService;
    }

    /** Checklist giấy tờ của đơn, nhóm theo ngựa, kèm trạng thái duyệt và các giấy tờ còn thiếu. */
    @Operation(summary = "[CUSTOMER, TRANSPORT_SPECIALIST, LOGISTICS_MANAGER] Checklist giấy tờ của đơn",
            description = "Quyền truy cập: CUSTOMER (chỉ đơn của mình, đơn người khác trả 404), TRANSPORT_SPECIALIST và LOGISTICS_MANAGER (mọi đơn). "
                    + "Nhóm theo ngựa; mỗi ngựa có approvalStatus của từng giấy tờ và danh sách loại giấy tờ còn thiếu (MISSING).")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'TRANSPORT_SPECIALIST', 'LOGISTICS_MANAGER')")
    @GetMapping("/orders/{id}/documents")
    public OrderDocumentChecklistResponse getOrderDocuments(@PathVariable UUID id) {
        return legalDocumentService.getOrderDocuments(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(), id);
    }
}
