package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import umastar.dto.request.ReviewDocumentRequest;
import umastar.dto.request.SubmitDocumentRequest;
import umastar.dto.request.UploadDocumentRequest;
import umastar.dto.response.DocumentReminderResponse;
import umastar.dto.response.DocumentReviewResponse;
import umastar.dto.response.LegalDocumentResponse;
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

    /** Tải file giấy tờ lên (gửi kèm trong cùng request) và chuyển giấy tờ sang SUBMITTED. */
    @Operation(summary = "[CUSTOMER, TRANSPORT_SPECIALIST] Tải giấy tờ lên",
            description = "Quyền truy cập: CUSTOMER (chỉ giấy tờ của đơn mình, của người khác trả 404) và TRANSPORT_SPECIALIST. multipart/form-data: "
                    + "file (PDF/JPG/PNG tối đa 10 MB), docNumber (bắt buộc), issueDate/expiryDate (yyyy-MM-dd; ngày cấp không ở tương lai, hết hạn sau ngày cấp "
                    + "và còn hạn tới ngày đến dự kiến), docTypeOther (giấy tờ OTHER). Chỉ khi đơn đang DOC_PROCESSING và giấy tờ đang MISSING hoặc REJECTED; "
                    + "thành công thì giấy tờ sang SUBMITTED, ghi người tải lên và thời điểm nộp.")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'TRANSPORT_SPECIALIST')")
    @PostMapping(value = "/documents/{id}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public LegalDocumentResponse uploadDocument(@PathVariable UUID id,
                                                @Valid @ModelAttribute UploadDocumentRequest request,
                                                @RequestPart("file") MultipartFile file) {
        return legalDocumentService.uploadDocument(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(), id, request, file);
    }

    /** Nộp giấy tờ đã tải lên cho cơ quan chức năng, chuyển SUBMITTED → UNDER_REVIEW. */
    @Operation(summary = "[TRANSPORT_SPECIALIST] Nộp giấy tờ lên cơ quan chức năng",
            description = "Quyền truy cập: Chỉ TRANSPORT_SPECIALIST. Bắt buộc agency (MINISTRY_OF_AGRICULTURE, CUSTOMS, QUARANTINE_UNIT) và agencyRefNo. "
                    + "Chỉ khi đơn đang DOC_PROCESSING và giấy tờ đang SUBMITTED (khác trả 409); thành công thì giấy tờ sang UNDER_REVIEW.")
    @PreAuthorize("hasRole('TRANSPORT_SPECIALIST')")
    @PatchMapping("/documents/{id}/submit")
    public LegalDocumentResponse submitToAgency(@PathVariable UUID id, @Valid @RequestBody SubmitDocumentRequest request) {
        return legalDocumentService.submitToAgency(id, request);
    }

    /** Cập nhật kết quả duyệt giấy tờ; đủ 100% giấy tờ được duyệt thì đơn tự chuyển sang READY. */
    @Operation(summary = "[TRANSPORT_SPECIALIST] Cập nhật kết quả duyệt giấy tờ",
            description = "Quyền truy cập: Chỉ TRANSPORT_SPECIALIST. decision = APPROVED hoặc REJECTED (REJECTED bắt buộc rejectReason). Chỉ giấy tờ UNDER_REVIEW "
                    + "của đơn đang DOC_PROCESSING (khác trả 409). Duyệt giấy tờ cuối cùng thì đơn sang READY và khách hàng, Coordinator nhận thông báo "
                    + "CLEARANCE_DONE; từ chối thì khách hàng nhận thông báo DOC_REQUIRED để tải lại. Response kèm trạng thái hiện tại của đơn.")
    @PreAuthorize("hasRole('TRANSPORT_SPECIALIST')")
    @PatchMapping("/documents/{id}/review")
    public DocumentReviewResponse reviewDocument(@PathVariable UUID id, @Valid @RequestBody ReviewDocumentRequest request) {
        return legalDocumentService.reviewDocument(SecurityUtils.getCurrentUserId(), id, request);
    }

    /** Nhắc khách hàng bổ sung các giấy tờ còn thiếu hoặc bị từ chối của đơn. */
    @Operation(summary = "[TRANSPORT_SPECIALIST] Nhắc khách bổ sung giấy tờ",
            description = "Quyền truy cập: Chỉ TRANSPORT_SPECIALIST. Chỉ khi đơn đang DOC_PROCESSING và còn giấy tờ MISSING/REJECTED (không còn trả 409). "
                    + "Tối đa 1 lần mỗi 24 giờ cho mỗi đơn (quá sớm trả 429). Khách hàng nhận thông báo DOC_REQUIRED liệt kê giấy tờ cần bổ sung.")
    @PreAuthorize("hasRole('TRANSPORT_SPECIALIST')")
    @PostMapping("/orders/{id}/documents/remind")
    public DocumentReminderResponse remindMissingDocuments(@PathVariable UUID id) {
        return legalDocumentService.remindMissingDocuments(id);
    }
}
