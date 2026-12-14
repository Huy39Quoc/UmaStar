package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import umastar.dto.request.SubmitDocumentRequest;
import umastar.dto.request.UploadDocumentRequest;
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
