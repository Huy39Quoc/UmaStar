package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.dto.response.OrderDocumentChecklistResponse;
import umastar.entity.Customer;
import umastar.entity.Horse;
import umastar.entity.LegalDocument;
import umastar.entity.OrderHorse;
import umastar.entity.TransportOrder;
import umastar.entity.User;
import umastar.enums.ApprovalStatus;
import umastar.enums.DocType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.LegalDocumentMapper;
import umastar.repository.CustomerRepository;
import umastar.repository.LegalDocumentRepository;
import umastar.repository.TransportOrderRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LegalDocumentServiceImplTest {

    @Mock
    private TransportOrderRepository orderRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private LegalDocumentRepository legalDocumentRepository;

    private LegalDocumentServiceImpl service() {
        return new LegalDocumentServiceImpl(orderRepository, customerRepository, legalDocumentRepository,
                new LegalDocumentMapper());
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

        // Other customer sees ORDER_NOT_FOUND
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

        // Specialist can read without customer lookup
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

    private static Customer customer(UUID custId, UUID userId) {
        User u = new User();
        u.setId(userId);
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
