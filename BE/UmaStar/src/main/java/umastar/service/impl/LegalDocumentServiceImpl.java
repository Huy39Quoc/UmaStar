package umastar.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import umastar.dto.request.SubmitDocumentRequest;
import umastar.dto.request.UploadDocumentRequest;
import umastar.dto.response.LegalDocumentResponse;
import umastar.dto.response.OrderDocumentChecklistResponse;
import umastar.entity.Customer;
import umastar.entity.LegalDocument;
import umastar.entity.TransportOrder;
import umastar.enums.ApprovalStatus;
import umastar.enums.DocType;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.LegalDocumentMapper;
import umastar.repository.CustomerRepository;
import umastar.repository.LegalDocumentRepository;
import umastar.repository.TransportOrderRepository;
import umastar.repository.UserRepository;
import umastar.service.FileStorageService;
import umastar.service.LegalDocumentService;
import umastar.service.NotificationService;
import umastar.statemachine.ApprovalStateMachine;
import umastar.storage.FileCategory;
import umastar.storage.StoredFile;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

@Service
public class LegalDocumentServiceImpl implements LegalDocumentService {

    private static final Logger log = LoggerFactory.getLogger(LegalDocumentServiceImpl.class);

    private final TransportOrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final LegalDocumentRepository legalDocumentRepository;
    private final UserRepository userRepository;
    private final LegalDocumentMapper legalDocumentMapper;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;
    private final Clock clock;

    @Autowired
    public LegalDocumentServiceImpl(TransportOrderRepository orderRepository,
                                    CustomerRepository customerRepository,
                                    LegalDocumentRepository legalDocumentRepository,
                                    UserRepository userRepository,
                                    LegalDocumentMapper legalDocumentMapper,
                                    FileStorageService fileStorageService,
                                    NotificationService notificationService) {
        this(orderRepository, customerRepository, legalDocumentRepository, userRepository, legalDocumentMapper,
                fileStorageService, notificationService, Clock.systemUTC());
    }

    LegalDocumentServiceImpl(TransportOrderRepository orderRepository,
                             CustomerRepository customerRepository,
                             LegalDocumentRepository legalDocumentRepository,
                             UserRepository userRepository,
                             LegalDocumentMapper legalDocumentMapper,
                             FileStorageService fileStorageService,
                             NotificationService notificationService,
                             Clock clock) {
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.legalDocumentRepository = legalDocumentRepository;
        this.userRepository = userRepository;
        this.legalDocumentMapper = legalDocumentMapper;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public OrderDocumentChecklistResponse getOrderDocuments(UUID userId, Role role, UUID orderId) {
        TransportOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));
        if (role == Role.CUSTOMER && !order.getCustomer().getId().equals(findCustomer(userId).getId())) {
            throw new AppException(ErrorCode.ORDER_NOT_FOUND);
        }
        return legalDocumentMapper.toChecklist(order, legalDocumentRepository.findByOrderId(orderId));
    }

    /**
     * Thứ tự: quyền sở hữu → đơn đang xử lý giấy tờ → đồ thị trạng thái giấy tờ → ngày tháng → LƯU FILE → ghi dữ liệu. Chỉ khi mọi
     * kiểm tra qua mới lưu file; nếu ghi dữ liệu lỗi thì file vừa lưu bị xóa. Lần tải lại xóa lý do từ chối và kết quả xác minh cũ.
     */
    @Override
    @Transactional
    public LegalDocumentResponse uploadDocument(UUID userId, Role role, UUID documentId,
                                                UploadDocumentRequest request, MultipartFile file) {
        LegalDocument document = legalDocumentRepository.findWithOrderById(documentId)
                .orElseThrow(() -> new AppException(ErrorCode.DOCUMENT_NOT_FOUND));
        TransportOrder order = document.getOrder();
        boolean byCustomer = role == Role.CUSTOMER;
        if (byCustomer && !order.getCustomer().getId().equals(findCustomer(userId).getId())) {
            throw new AppException(ErrorCode.DOCUMENT_NOT_FOUND);
        }
        if (order.getStatus() != OrderStatus.DOC_PROCESSING) {
            throw new AppException(ErrorCode.DOCUMENT_ORDER_NOT_PROCESSING);
        }
        ApprovalStateMachine.requireTransition(document.getApprovalStatus(), ApprovalStatus.SUBMITTED);
        validateDates(request, order);
        String docTypeOther = resolveDocTypeOther(document, request);

        StoredFile stored = fileStorageService.store(file, FileCategory.DOCUMENT);
        String previousPath = document.getFileUrl();
        LegalDocument saved;
        try {
            document.setDocNumber(request.docNumber());
            document.setFileUrl(stored.path());
            document.setIssueDate(request.issueDate());
            document.setExpiryDate(request.expiryDate());
            document.setDocTypeOther(docTypeOther);
            document.setUploadedBy(userRepository.getReferenceById(userId));
            document.setSubmittedAt(clock.instant());
            document.setApprovalStatus(ApprovalStatus.SUBMITTED);
            document.setAgency(null);
            document.setAgencyRefNo(null);
            document.setRejectReason(null);
            document.setVerifiedBy(null);
            document.setApprovedAt(null);
            saved = legalDocumentRepository.saveAndFlush(document);
        } catch (RuntimeException e) {
            deleteQuietly(stored.path());
            throw e;
        }
        if (previousPath != null && !previousPath.equals(stored.path())) {
            deleteAfterCommit(previousPath);
        }

        if (byCustomer && order.getSpecialist() != null) {
            notificationService.notify(order.getSpecialist().getId(), NotificationType.ORDER_UPDATE,
                    "Khách hàng đã tải giấy tờ lên cho đơn " + order.getOrderCode(),
                    "Ngựa " + document.getHorse().getName() + " - giấy tờ " + document.getDocType() + " đang chờ nộp cơ quan chức năng.",
                    order.getId(), null);
        }
        return legalDocumentMapper.toLegalDocumentResponse(saved);
    }

    @Override
    @Transactional
    public LegalDocumentResponse submitToAgency(UUID documentId, SubmitDocumentRequest request) {
        LegalDocument document = legalDocumentRepository.findWithOrderById(documentId)
                .orElseThrow(() -> new AppException(ErrorCode.DOCUMENT_NOT_FOUND));
        if (document.getOrder().getStatus() != OrderStatus.DOC_PROCESSING) {
            throw new AppException(ErrorCode.DOCUMENT_ORDER_NOT_PROCESSING);
        }
        ApprovalStateMachine.requireTransition(document.getApprovalStatus(), ApprovalStatus.UNDER_REVIEW);

        document.setAgency(request.agency());
        document.setAgencyRefNo(request.agencyRefNo());
        document.setApprovalStatus(ApprovalStatus.UNDER_REVIEW);
        return legalDocumentMapper.toLegalDocumentResponse(legalDocumentRepository.saveAndFlush(document));
    }

    private Customer findCustomer(UUID userId) {
        return customerRepository.findByUserId(userId)
                .orElseThrow(() -> new AppException(ErrorCode.CUSTOMER_NOT_FOUND));
    }

    /** Ngày cấp không ở tương lai; ngày hết hạn sau ngày cấp và không trước ngày đến dự kiến (hoặc ngày khởi hành nếu đơn không có ngày đến). */
    private void validateDates(UploadDocumentRequest request, TransportOrder order) {
        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        LocalDate issueDate = request.issueDate();
        LocalDate expiryDate = request.expiryDate();
        if (issueDate != null && issueDate.isAfter(today)) {
            throw new AppException(ErrorCode.DOCUMENT_INVALID_DATES, "Ngày cấp không được ở tương lai");
        }
        if (expiryDate != null) {
            if (issueDate != null && !expiryDate.isAfter(issueDate)) {
                throw new AppException(ErrorCode.DOCUMENT_INVALID_DATES, "Ngày hết hạn phải sau ngày cấp");
            }
            Instant expectedArrival = order.getRequestedArrival() != null ? order.getRequestedArrival() : order.getRequestedDeparture();
            LocalDate arrivalDate = expectedArrival.atOffset(ZoneOffset.UTC).toLocalDate();
            if (expiryDate.isBefore(arrivalDate)) {
                throw new AppException(ErrorCode.DOCUMENT_INVALID_DATES,
                        "Giấy tờ phải còn hạn tới ngày đến dự kiến (" + arrivalDate + ")");
            }
        }
    }

    /** Giấy tờ OTHER bắt buộc có mô tả: lấy từ yêu cầu, nếu không có thì giữ mô tả đã được tự sinh khi duyệt đơn. Loại khác giữ nguyên. */
    private static String resolveDocTypeOther(LegalDocument document, UploadDocumentRequest request) {
        if (document.getDocType() != DocType.OTHER) {
            return document.getDocTypeOther();
        }
        String description = request.docTypeOther() != null ? request.docTypeOther() : document.getDocTypeOther();
        if (description == null || description.isBlank()) {
            throw new AppException(ErrorCode.DOCUMENT_OTHER_DESCRIPTION_REQUIRED);
        }
        return description;
    }

    /** Xóa file cũ sau khi giao dịch thành công để lỗi ở bước sau không làm mất file mà dữ liệu vẫn đang trỏ tới. */
    private void deleteAfterCommit(String path) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteQuietly(path);
                }
            });
        } else {
            deleteQuietly(path);
        }
    }

    private void deleteQuietly(String path) {
        try {
            fileStorageService.delete(path);
        } catch (RuntimeException e) {
            log.warn("Không xóa được file {}: {}", path, e.getMessage());
        }
    }
}
