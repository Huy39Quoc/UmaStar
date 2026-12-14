package umastar.service;

import org.springframework.web.multipart.MultipartFile;
import umastar.dto.request.ReviewDocumentRequest;
import umastar.dto.request.SubmitDocumentRequest;
import umastar.dto.request.UploadDocumentRequest;
import umastar.dto.response.DocumentReminderResponse;
import umastar.dto.response.DocumentReviewResponse;
import umastar.dto.response.LegalDocumentResponse;
import umastar.dto.response.OrderDocumentChecklistResponse;
import umastar.enums.Role;

import java.util.UUID;

/** Nghiệp vụ giấy tờ pháp lý của đơn vận chuyển (Flow 2). Quyền theo role do controller kiểm tra, service lo phạm vi dữ liệu. */
public interface LegalDocumentService {

    /**
     * Checklist giấy tờ của một đơn, nhóm theo ngựa. Khách hàng chỉ xem được đơn của mình (đơn của người khác hoặc không tồn tại
     * đều báo ORDER_NOT_FOUND); nhân viên xem được mọi đơn.
     */
    OrderDocumentChecklistResponse getOrderDocuments(UUID userId, Role role, UUID orderId);

    /**
     * Tải file giấy tờ lên và chuyển giấy tờ sang SUBMITTED. Khách hàng chỉ tải được cho giấy tờ của đơn mình (đơn người khác trả
     * DOCUMENT_NOT_FOUND); Specialist tải được cho mọi đơn. Chỉ khi đơn đang DOC_PROCESSING và giấy tờ đang MISSING hoặc REJECTED
     * (tải lại sau khi bị từ chối). Mọi kiểm tra chạy trước khi lưu file nên bị từ chối thì không để lại file rác; file của lần
     * tải trước (nếu có) được xóa sau khi lưu thành công.
     */
    LegalDocumentResponse uploadDocument(UUID userId, Role role, UUID documentId, UploadDocumentRequest request, MultipartFile file);

    /**
     * Specialist nộp giấy tờ đã tải lên cho cơ quan chức năng: SUBMITTED → UNDER_REVIEW, ghi cơ quan và mã hồ sơ. Chỉ khi đơn
     * đang DOC_PROCESSING (DOCUMENT_ORDER_NOT_PROCESSING) và giấy tờ đang SUBMITTED (khác thì 409 từ ApprovalStateMachine).
     */
    LegalDocumentResponse submitToAgency(UUID documentId, SubmitDocumentRequest request);

    /**
     * Specialist cập nhật kết quả duyệt giấy tờ đang UNDER_REVIEW (đơn phải đang DOC_PROCESSING). APPROVED: ghi người xác minh và
     * thời điểm duyệt; nếu đây là giấy tờ cuối cùng chưa duyệt (100% giấy tờ của đơn đã APPROVED) thì đơn tự chuyển sang READY và
     * khách hàng cùng Coordinator nhận thông báo CLEARANCE_DONE. REJECTED: bắt buộc có lý do, ghi người xác minh, đơn giữ nguyên
     * DOC_PROCESSING để khách tải lại giấy tờ và khách hàng được thông báo (DOC_REQUIRED).
     */
    DocumentReviewResponse reviewDocument(UUID specialistId, UUID documentId, ReviewDocumentRequest request);

    /**
     * Specialist nhắc khách hàng bổ sung giấy tờ của đơn (gửi thông báo DOC_REQUIRED). Chỉ khi đơn đang DOC_PROCESSING và còn giấy tờ
     * MISSING hoặc REJECTED (DOCUMENT_NOTHING_TO_REMIND nếu không còn); tối đa một lần mỗi 24 giờ cho mỗi đơn
     * (DOCUMENT_REMINDER_TOO_SOON, HTTP 429).
     */
    DocumentReminderResponse remindMissingDocuments(UUID orderId);
}
