package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import umastar.dto.request.ReviewDocumentRequest;
import umastar.dto.request.SubmitDocumentRequest;
import umastar.dto.request.UploadDocumentRequest;
import umastar.dto.response.DocumentReminderResponse;
import umastar.dto.response.DocumentReviewResponse;
import umastar.dto.response.LegalDocumentResponse;
import umastar.dto.response.OrderDocumentChecklistResponse;
import umastar.entity.Customer;
import umastar.entity.Horse;
import umastar.entity.LegalDocument;
import umastar.entity.OrderHorse;
import umastar.entity.TransportOrder;
import umastar.entity.User;
import umastar.enums.ApprovalStatus;
import umastar.enums.DocType;
import umastar.enums.IssuingAgency;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.enums.ReviewDecision;
import umastar.enums.Role;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.LegalDocumentMapper;
import umastar.repository.CustomerRepository;
import umastar.repository.LegalDocumentRepository;
import umastar.repository.TransportOrderRepository;
import umastar.repository.UserRepository;
import umastar.service.FileStorageService;
import umastar.service.NotificationService;
import umastar.storage.FileCategory;
import umastar.storage.StoredFile;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LegalDocumentServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    @Mock
    private TransportOrderRepository orderRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private LegalDocumentRepository legalDocumentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private FileStorageService fileStorageService;
    @Mock
    private NotificationService notificationService;

    private LegalDocumentServiceImpl service() {
        return new LegalDocumentServiceImpl(orderRepository, customerRepository, legalDocumentRepository,
                userRepository, new LegalDocumentMapper(), fileStorageService, notificationService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void getOrderDocumentsGroupsByHorseAndEnforcesCustomerOwnership() {
        UUID custUserId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        Customer owner = customer(UUID.randomUUID(), custUserId);
        Customer other = customer(UUID.randomUUID(), otherUserId);

        Horse h1 = horse(UUID.randomUUID(), "Alpha");
        Horse h2 = horse(UUID.randomUUID(), "Beta");
        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode("ORD-DOC-1");
        order.setCustomer(owner);
        order.setStatus(OrderStatus.DOC_PROCESSING);
        addOrderHorse(order, h1);
        addOrderHorse(order, h2);

        User uploader = new User();
        uploader.setFullName("Trần Thị Tải");
        User verifier = new User();
        verifier.setFullName("Nguyễn Văn Duyệt");

        LegalDocument d1 = doc(order, h1, DocType.HEALTH_CERT, ApprovalStatus.APPROVED, uploader, verifier);
        LegalDocument d2 = doc(order, h1, DocType.IMPORT_PERMIT, ApprovalStatus.MISSING, null, null);
        LegalDocument d3 = doc(order, h2, DocType.HEALTH_CERT, ApprovalStatus.REJECTED, uploader, verifier);
        d3.setRejectReason("Mờ chữ");

        when(orderRepository.findWithDetailsById(order.getId())).thenReturn(Optional.of(order));
        when(customerRepository.findByUserId(custUserId)).thenReturn(Optional.of(owner));
        when(customerRepository.findByUserId(otherUserId)).thenReturn(Optional.of(other));
        when(legalDocumentRepository.findByOrderId(order.getId())).thenReturn(List.of(d2, d1, d3));

        assertEquals(ErrorCode.ORDER_NOT_FOUND,
                assertThrows(AppException.class,
                        () -> service().getOrderDocuments(otherUserId, Role.CUSTOMER, order.getId())).getErrorCode());

        OrderDocumentChecklistResponse checklist = service().getOrderDocuments(custUserId, Role.CUSTOMER, order.getId());
        assertEquals(3, checklist.totalCount());
        assertEquals(1, checklist.approvedCount());
        assertEquals(1, checklist.missingCount());
        assertEquals(1, checklist.rejectedCount());
        assertFalse(checklist.complete());
        assertEquals(2, checklist.horses().size());
        assertEquals(List.of(DocType.IMPORT_PERMIT), checklist.horses().get(0).missingDocTypes());
        assertEquals(DocType.IMPORT_PERMIT, checklist.horses().get(0).documents().get(0).docType());
        assertEquals(DocType.HEALTH_CERT, checklist.horses().get(0).documents().get(1).docType());
        assertEquals("Trần Thị Tải", checklist.horses().get(0).documents().get(1).uploadedByName());
        assertEquals("Nguyễn Văn Duyệt", checklist.horses().get(0).documents().get(1).verifiedByName());

        assertEquals(3, service().getOrderDocuments(UUID.randomUUID(), Role.TRANSPORT_SPECIALIST, order.getId()).totalCount());
    }

    @Test
    void getOrderDocumentsMarksEmptyChecklistComplete() {
        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode("ORD-DOC-EMPTY");
        order.setStatus(OrderStatus.READY);
        Horse h1 = horse(UUID.randomUUID(), "Solo");
        addOrderHorse(order, h1);

        when(orderRepository.findWithDetailsById(order.getId())).thenReturn(Optional.of(order));
        when(legalDocumentRepository.findByOrderId(order.getId())).thenReturn(List.of());

        OrderDocumentChecklistResponse res = service().getOrderDocuments(UUID.randomUUID(), Role.LOGISTICS_MANAGER, order.getId());
        assertEquals(0, res.totalCount());
        assertTrue(res.complete());
        assertEquals(1, res.horses().size());
        assertTrue(res.horses().get(0).complete());
    }

    @Test
    void uploadDocumentValidatesDatesOtherDescDeletesOldFileAndNotifiesSpecialist() {
        UUID custUserId = UUID.randomUUID();
        UUID specId = UUID.randomUUID();
        Customer owner = customer(UUID.randomUUID(), custUserId);
        User specialist = new User();
        specialist.setId(specId);
        Horse h1 = horse(UUID.randomUUID(), "Kitasan");

        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode("ORD-UP-1");
        order.setCustomer(owner);
        order.setSpecialist(specialist);
        order.setStatus(OrderStatus.DOC_PROCESSING);
        order.setRequestedDeparture(Instant.parse("2026-12-20T08:00:00Z"));
        order.setRequestedArrival(Instant.parse("2026-12-22T08:00:00Z"));

        LegalDocument otherDoc = doc(order, h1, DocType.OTHER, ApprovalStatus.REJECTED, owner.getUser(), specialist);
        otherDoc.setFileUrl("documents/2026/12/old.pdf");
        otherDoc.setRejectReason("Thiếu trang 2");
        otherDoc.setAgency(IssuingAgency.CUSTOMS);
        otherDoc.setAgencyRefNo("OLD-REF");

        MockMultipartFile file = new MockMultipartFile("file", "cert.pdf", "application/pdf", "%PDF-1.4".getBytes());

        when(legalDocumentRepository.findWithOrderById(otherDoc.getId())).thenReturn(Optional.of(otherDoc));
        when(customerRepository.findByUserId(custUserId)).thenReturn(Optional.of(owner));

        // Invalid dates rejected before calling fileStorageService
        UploadDocumentRequest futureIssue = new UploadDocumentRequest("DOC-1", LocalDate.of(2026, 12, 15),
                LocalDate.of(2026, 12, 25), "Giấy khác");
        assertEquals(ErrorCode.DOCUMENT_INVALID_DATES,
                assertThrows(AppException.class,
                        () -> service().uploadDocument(custUserId, Role.CUSTOMER, otherDoc.getId(), futureIssue, file))
                        .getErrorCode());

        UploadDocumentRequest expiredEarly = new UploadDocumentRequest("DOC-1", LocalDate.of(2026, 12, 10),
                LocalDate.of(2026, 12, 21), "Giấy khác");
        assertEquals(ErrorCode.DOCUMENT_INVALID_DATES,
                assertThrows(AppException.class,
                        () -> service().uploadDocument(custUserId, Role.CUSTOMER, otherDoc.getId(), expiredEarly, file))
                        .getErrorCode());

        // Missing OTHER description rejected
        UploadDocumentRequest missingOther = new UploadDocumentRequest("DOC-1", LocalDate.of(2026, 12, 10),
                LocalDate.of(2026, 12, 25), null);
        assertEquals(ErrorCode.DOCUMENT_OTHER_DESCRIPTION_REQUIRED,
                assertThrows(AppException.class,
                        () -> service().uploadDocument(custUserId, Role.CUSTOMER, otherDoc.getId(), missingOther, file))
                        .getErrorCode());
        verifyNoInteractions(fileStorageService);

        // Valid re-upload succeeds, clears old rejection/agency fields, deletes previous file and notifies Specialist
        when(fileStorageService.store(file, FileCategory.DOCUMENT))
                .thenReturn(new StoredFile("documents/2026/12/new.pdf", "cert.pdf", "application/pdf", 8L));
        when(userRepository.getReferenceById(custUserId)).thenReturn(owner.getUser());
        when(legalDocumentRepository.saveAndFlush(otherDoc)).thenReturn(otherDoc);

        UploadDocumentRequest validReq = new UploadDocumentRequest("DOC-99", LocalDate.of(2026, 12, 10),
                LocalDate.of(2026, 12, 25), "Giấy kiểm tra đặc biệt");
        LegalDocumentResponse res = service().uploadDocument(custUserId, Role.CUSTOMER, otherDoc.getId(), validReq, file);

        assertEquals(ApprovalStatus.SUBMITTED, res.approvalStatus());
        assertEquals("DOC-99", res.docNumber());
        assertEquals("documents/2026/12/new.pdf", res.fileUrl());
        assertNull(res.rejectReason());
        assertNull(res.agency());
        assertNull(res.agencyRefNo());
        assertNull(res.verifiedByName());
        assertNull(res.approvedAt());
        verify(fileStorageService).delete("documents/2026/12/old.pdf");
        verify(notificationService).notify(eq(specId), eq(NotificationType.ORDER_UPDATE),
                anyString(), anyString(), eq(order.getId()), eq(null));
    }

    @Test
    void uploadDocumentCleansUpNewFileIfDatabaseSaveFailsAndSubmitToAgencyTransitionsState() {
        UUID specId = UUID.randomUUID();
        User spec = new User();
        spec.setId(specId);
        spec.setFullName("Specialist");

        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setStatus(OrderStatus.DOC_PROCESSING);
        order.setRequestedDeparture(Instant.parse("2026-12-20T08:00:00Z"));
        LegalDocument doc = doc(order, horse(UUID.randomUUID(), "Orfevre"), DocType.HEALTH_CERT,
                ApprovalStatus.MISSING, null, null);
        MockMultipartFile file = new MockMultipartFile("file", "cert.pdf", "application/pdf", "%PDF-1.4".getBytes());

        when(legalDocumentRepository.findWithOrderById(doc.getId())).thenReturn(Optional.of(doc));
        when(fileStorageService.store(file, FileCategory.DOCUMENT))
                .thenReturn(new StoredFile("documents/2026/12/orphan.pdf", "cert.pdf", "application/pdf", 8L));
        when(userRepository.getReferenceById(specId)).thenReturn(spec);
        when(legalDocumentRepository.saveAndFlush(any())).thenThrow(new RuntimeException("DB fail"));

        assertThrows(RuntimeException.class, () -> service().uploadDocument(specId, Role.TRANSPORT_SPECIALIST, doc.getId(),
                new UploadDocumentRequest("HC-1", null, null, null), file));
        verify(fileStorageService).delete("documents/2026/12/orphan.pdf");

        // submitToAgency transitions SUBMITTED -> UNDER_REVIEW
        doc.setApprovalStatus(ApprovalStatus.SUBMITTED);
        doReturn(doc).when(legalDocumentRepository).saveAndFlush(doc);
        LegalDocumentResponse submitted = service().submitToAgency(doc.getId(),
                new SubmitDocumentRequest(IssuingAgency.QUARANTINE_UNIT, "Q-2026-001"));
        assertEquals(ApprovalStatus.UNDER_REVIEW, submitted.approvalStatus());
        assertEquals(IssuingAgency.QUARANTINE_UNIT, submitted.agency());
        assertEquals("Q-2026-001", submitted.agencyRefNo());

        // Calling submitToAgency again returns 409 DOCUMENT_INVALID_STATUS_TRANSITION
        assertEquals(ErrorCode.DOCUMENT_INVALID_STATUS_TRANSITION,
                assertThrows(AppException.class, () -> service().submitToAgency(doc.getId(),
                        new SubmitDocumentRequest(IssuingAgency.CUSTOMS, "C-2"))).getErrorCode());
    }

    @Test
    void reviewDocumentPromotesOrderToReadyWhenAllApprovedAndRejectsWithReason() {
        UUID specId = UUID.randomUUID();
        UUID coordId = UUID.randomUUID();
        User spec = new User();
        spec.setId(specId);
        spec.setFullName("Specialist");
        User coord = new User();
        coord.setId(coordId);

        Customer owner = customer(UUID.randomUUID(), UUID.randomUUID());
        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode("ORD-REV-1");
        order.setCustomer(owner);
        order.setCoordinator(coord);
        order.setStatus(OrderStatus.DOC_PROCESSING);

        Horse h1 = horse(UUID.randomUUID(), "Symboli Rudolf");
        LegalDocument doc1 = doc(order, h1, DocType.HEALTH_CERT, ApprovalStatus.UNDER_REVIEW, owner.getUser(), null);
        LegalDocument doc2 = doc(order, h1, DocType.IMPORT_PERMIT, ApprovalStatus.UNDER_REVIEW, owner.getUser(), null);

        when(legalDocumentRepository.findWithOrderById(doc1.getId())).thenReturn(Optional.of(doc1));
        when(legalDocumentRepository.findWithOrderById(doc2.getId())).thenReturn(Optional.of(doc2));
        when(orderRepository.lockById(order.getId())).thenReturn(Optional.of(order));
        when(userRepository.getReferenceById(specId)).thenReturn(spec);
        when(legalDocumentRepository.saveAndFlush(any(LegalDocument.class))).thenAnswer(inv -> inv.getArgument(0));
        when(legalDocumentRepository.findByOrderId(order.getId())).thenReturn(List.of(doc1, doc2));

        // Missing rejectReason when REJECTED -> 400 DOCUMENT_REJECT_REASON_REQUIRED
        assertEquals(ErrorCode.DOCUMENT_REJECT_REASON_REQUIRED,
                assertThrows(AppException.class, () -> service().reviewDocument(specId, doc1.getId(),
                        new ReviewDocumentRequest(ReviewDecision.REJECTED, "  "))).getErrorCode());

        // Reject doc1 -> keeps DOC_PROCESSING, clears approvedAt, notifies Customer
        DocumentReviewResponse rejected = service().reviewDocument(specId, doc1.getId(),
                new ReviewDocumentRequest(ReviewDecision.REJECTED, "Hết hạn sớm"));
        assertEquals(ApprovalStatus.REJECTED, rejected.document().approvalStatus());
        assertEquals(OrderStatus.DOC_PROCESSING, rejected.orderStatus());
        verify(notificationService).notify(eq(owner.getUser().getId()), eq(NotificationType.DOC_REQUIRED),
                anyString(), anyString(), eq(order.getId()), eq(null));

        // Approve doc2 while doc1 still REJECTED -> order stays DOC_PROCESSING
        DocumentReviewResponse partial = service().reviewDocument(specId, doc2.getId(),
                new ReviewDocumentRequest(ReviewDecision.APPROVED, null));
        assertEquals(ApprovalStatus.APPROVED, partial.document().approvalStatus());
        assertEquals(OrderStatus.DOC_PROCESSING, partial.orderStatus());

        // Re-submit & approve final doc1 -> order moves to READY + CLEARANCE_DONE to Customer and Coordinator
        doc1.setApprovalStatus(ApprovalStatus.UNDER_REVIEW);
        when(orderRepository.saveAndFlush(order)).thenReturn(order);
        DocumentReviewResponse cleared = service().reviewDocument(specId, doc1.getId(),
                new ReviewDocumentRequest(ReviewDecision.APPROVED, null));
        assertEquals(OrderStatus.READY, cleared.orderStatus());
        verify(notificationService).notify(eq(owner.getUser().getId()), eq(NotificationType.CLEARANCE_DONE),
                anyString(), anyString(), eq(order.getId()), eq(null));
        verify(notificationService).notify(eq(coordId), eq(NotificationType.CLEARANCE_DONE),
                anyString(), anyString(), eq(order.getId()), eq(null));
    }

    @Test
    void remindMissingDocumentsEnforcesOutstandingDocsAndCooldown() {
        Customer owner = customer(UUID.randomUUID(), UUID.randomUUID());
        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode("ORD-REM-1");
        order.setCustomer(owner);
        order.setStatus(OrderStatus.DOC_PROCESSING);

        Horse h1 = horse(UUID.randomUUID(), "Vodka");
        LegalDocument missing = doc(order, h1, DocType.VACCINATION_CERT, ApprovalStatus.MISSING, null, null);
        LegalDocument rejected = doc(order, h1, DocType.HEALTH_CERT, ApprovalStatus.REJECTED, null, null);
        rejected.setRejectReason("Thiếu chữ ký");

        when(orderRepository.findWithDetailsById(order.getId())).thenReturn(Optional.of(order));
        when(legalDocumentRepository.findByOrderId(order.getId())).thenReturn(List.of(
                doc(order, h1, DocType.IMPORT_PERMIT, ApprovalStatus.UNDER_REVIEW, null, null)));

        // Nothing missing/rejected -> 409 DOCUMENT_NOTHING_TO_REMIND
        assertEquals(ErrorCode.DOCUMENT_NOTHING_TO_REMIND,
                assertThrows(AppException.class, () -> service().remindMissingDocuments(order.getId()))
                        .getErrorCode());

        // Cooldown active within 24h -> 429 DOCUMENT_REMINDER_TOO_SOON
        when(legalDocumentRepository.findByOrderId(order.getId())).thenReturn(List.of(missing, rejected));
        when(notificationService.existsSince(eq(order.getId()), eq(NotificationType.DOC_REQUIRED),
                eq(LegalDocumentServiceImpl.DOC_REMINDER_TITLE_PREFIX), eq(NOW.minus(LegalDocumentServiceImpl.REMINDER_INTERVAL))))
                .thenReturn(true);
        assertEquals(ErrorCode.DOCUMENT_REMINDER_TOO_SOON,
                assertThrows(AppException.class, () -> service().remindMissingDocuments(order.getId()))
                        .getErrorCode());

        // Outside cooldown -> sends DOC_REQUIRED notification with counts
        when(notificationService.existsSince(eq(order.getId()), eq(NotificationType.DOC_REQUIRED),
                eq(LegalDocumentServiceImpl.DOC_REMINDER_TITLE_PREFIX), eq(NOW.minus(LegalDocumentServiceImpl.REMINDER_INTERVAL))))
                .thenReturn(false);
        DocumentReminderResponse res = service().remindMissingDocuments(order.getId());
        assertEquals(1, res.missingCount());
        assertEquals(1, res.rejectedCount());
        assertEquals(NOW, res.remindedAt());
        verify(notificationService).notify(eq(owner.getUser().getId()), eq(NotificationType.DOC_REQUIRED),
                eq("Nhắc bổ sung giấy tờ - đơn ORD-REM-1"), anyString(), eq(order.getId()), eq(null));
    }

    private static Customer customer(UUID custId, UUID userId) {
        User u = new User();
        u.setId(userId);
        u.setFullName("Customer");
        Customer c = new Customer();
        c.setId(custId);
        c.setUser(u);
        return c;
    }

    private static Horse horse(UUID id, String name) {
        Horse h = new Horse();
        h.setId(id);
        h.setName(name);
        h.setMicrochipNo("123456789012345");
        return h;
    }

    private static void addOrderHorse(TransportOrder order, Horse horse) {
        OrderHorse oh = new OrderHorse();
        oh.setOrder(order);
        oh.setHorse(horse);
        order.getOrderHorses().add(oh);
    }

    private static LegalDocument doc(TransportOrder order, Horse horse, DocType type, ApprovalStatus status,
                                     User uploadedBy, User verifiedBy) {
        LegalDocument d = new LegalDocument();
        d.setId(UUID.randomUUID());
        d.setOrder(order);
        d.setHorse(horse);
        d.setDocType(type);
        d.setApprovalStatus(status);
        d.setUploadedBy(uploadedBy);
        d.setVerifiedBy(verifiedBy);
        return d;
    }
}
