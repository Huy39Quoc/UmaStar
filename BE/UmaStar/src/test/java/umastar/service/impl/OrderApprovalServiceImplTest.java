package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.dto.request.ApproveOrderRequest;
import umastar.dto.request.AssignOrderRequest;
import umastar.dto.request.RejectOrderRequest;
import umastar.dto.response.OrderResponse;
import umastar.entity.City;
import umastar.entity.Country;
import umastar.entity.Customer;
import umastar.entity.Horse;
import umastar.entity.LegalDocument;
import umastar.entity.OrderHorse;
import umastar.entity.Regulation;
import umastar.entity.TransportOrder;
import umastar.entity.User;
import umastar.enums.ApprovalStatus;
import umastar.enums.DocType;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.TransportType;
import umastar.enums.UserStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.OrderMapper;
import umastar.repository.LegalDocumentRepository;
import umastar.repository.RegulationRepository;
import umastar.repository.TransportOrderRepository;
import umastar.repository.UserRepository;
import umastar.service.NotificationService;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderApprovalServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-06T10:00:00Z");
    private static final LocalDate TODAY_UTC = LocalDate.ofInstant(NOW, ZoneOffset.UTC);

    @Mock
    private TransportOrderRepository orderRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RegulationRepository regulationRepository;
    @Mock
    private LegalDocumentRepository legalDocumentRepository;
    @Mock
    private NotificationService notificationService;

    private OrderApprovalServiceImpl service() {
        return new OrderApprovalServiceImpl(orderRepository, userRepository, regulationRepository,
                legalDocumentRepository, new OrderMapper(), notificationService, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void approveOrderGeneratesMissingDocumentsAndTransitionsToDocProcessingOrReady() {
        UUID mgrId = UUID.randomUUID();
        User mgr = user(mgrId, Role.LOGISTICS_MANAGER, UserStatus.ACTIVE);
        User spec = user(UUID.randomUUID(), Role.TRANSPORT_SPECIALIST, UserStatus.ACTIVE);
        User coord = user(UUID.randomUUID(), Role.FLEET_COORDINATOR, UserStatus.ACTIVE);
        TransportOrder order = pendingOrder(2);

        Regulation reg = new Regulation();
        reg.setRequiredDocTypes(EnumSet.of(DocType.HEALTH_CERT, DocType.OTHER));

        when(orderRepository.findWithDetailsById(order.getId())).thenReturn(Optional.of(order));
        when(userRepository.findById(spec.getId())).thenReturn(Optional.of(spec));
        when(userRepository.findById(coord.getId())).thenReturn(Optional.of(coord));
        when(userRepository.getReferenceById(mgrId)).thenReturn(mgr);
        when(regulationRepository.findApplicableRegulations(
                order.getDestCountry().getId(), order.getDestCity().getId(), TODAY_UTC)).thenReturn(List.of(reg));
        when(orderRepository.saveAndFlush(order)).thenReturn(order);

        ApproveOrderRequest req = new ApproveOrderRequest(new BigDecimal("12500.00"), "USD", spec.getId(), coord.getId());
        OrderResponse res = service().approveOrder(mgrId, order.getId(), req);

        assertEquals(OrderStatus.DOC_PROCESSING, res.status());
        assertEquals(spec.getId(), res.specialist().id());
        assertEquals(coord.getId(), res.coordinator().id());
        assertEquals(NOW, res.approvedAt());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<LegalDocument>> docsCaptor = ArgumentCaptor.forClass(List.class);
        verify(legalDocumentRepository).saveAll(docsCaptor.capture());
        assertEquals(4, docsCaptor.getValue().size());
        assertEquals(ApprovalStatus.MISSING, docsCaptor.getValue().get(0).getApprovalStatus());
        assertEquals(OrderApprovalServiceImpl.OTHER_DOC_DESCRIPTION,
                docsCaptor.getValue().stream().filter(d -> d.getDocType() == DocType.OTHER).findFirst()
                        .orElseThrow().getDocTypeOther());

        verify(notificationService).notify(eq(order.getCustomer().getUser().getId()), eq(NotificationType.DOC_REQUIRED),
                anyString(), anyString(), eq(order.getId()), eq(null));
        verify(notificationService).notify(eq(spec.getId()), eq(NotificationType.ORDER_UPDATE),
                anyString(), anyString(), eq(order.getId()), eq(null));
        verify(notificationService).notify(eq(coord.getId()), eq(NotificationType.ORDER_UPDATE),
                anyString(), anyString(), eq(order.getId()), eq(null));

        // When no regulations require docs -> directly READY
        TransportOrder noDocOrder = pendingOrder(1);
        when(orderRepository.findWithDetailsById(noDocOrder.getId())).thenReturn(Optional.of(noDocOrder));
        when(regulationRepository.findApplicableRegulations(
                noDocOrder.getDestCountry().getId(), noDocOrder.getDestCity().getId(), TODAY_UTC)).thenReturn(List.of());
        when(orderRepository.saveAndFlush(noDocOrder)).thenReturn(noDocOrder);

        OrderResponse readyRes = service().approveOrder(mgrId, noDocOrder.getId(), req);
        assertEquals(OrderStatus.READY, readyRes.status());
        verify(notificationService).notify(eq(noDocOrder.getCustomer().getUser().getId()),
                eq(NotificationType.STATUS_UPDATE), anyString(), anyString(), eq(noDocOrder.getId()), eq(null));
    }

    @Test
    void approveOrderRejectsWrongAssigneeRoleOrInactiveOrNonPendingOrder() {
        TransportOrder order = pendingOrder(1);
        User wrongRole = user(UUID.randomUUID(), Role.DRIVER, UserStatus.ACTIVE);
        User inactiveCoord = user(UUID.randomUUID(), Role.FLEET_COORDINATOR, UserStatus.INACTIVE);

        when(orderRepository.findWithDetailsById(order.getId())).thenReturn(Optional.of(order));
        when(userRepository.findById(wrongRole.getId())).thenReturn(Optional.of(wrongRole));
        assertEquals(ErrorCode.ORDER_INVALID_ASSIGNEE,
                assertThrows(AppException.class, () -> service().approveOrder(UUID.randomUUID(), order.getId(),
                        new ApproveOrderRequest(new BigDecimal("100.00"), "USD", wrongRole.getId(), inactiveCoord.getId())))
                        .getErrorCode());

        User activeSpec = user(UUID.randomUUID(), Role.TRANSPORT_SPECIALIST, UserStatus.ACTIVE);
        when(userRepository.findById(activeSpec.getId())).thenReturn(Optional.of(activeSpec));
        when(userRepository.findById(inactiveCoord.getId())).thenReturn(Optional.of(inactiveCoord));
        assertEquals(ErrorCode.ORDER_INVALID_ASSIGNEE,
                assertThrows(AppException.class, () -> service().approveOrder(UUID.randomUUID(), order.getId(),
                        new ApproveOrderRequest(new BigDecimal("100.00"), "USD", activeSpec.getId(), inactiveCoord.getId())))
                        .getErrorCode());

        order.setStatus(OrderStatus.READY);
        assertEquals(ErrorCode.ORDER_INVALID_STATUS_TRANSITION,
                assertThrows(AppException.class, () -> service().approveOrder(UUID.randomUUID(), order.getId(),
                        new ApproveOrderRequest(new BigDecimal("100.00"), "USD", activeSpec.getId(), UUID.randomUUID())))
                        .getErrorCode());
    }

    @Test
    void rejectAndAssignEnforceStateAndPartialNotification() {
        TransportOrder order = pendingOrder(1);
        when(orderRepository.findWithDetailsById(order.getId())).thenReturn(Optional.of(order));

        // Cannot assign while still PENDING or empty body
        assertEquals(ErrorCode.INVALID_REQUEST,
                assertThrows(AppException.class, () -> service().assignOrder(order.getId(), new AssignOrderRequest(null, null)))
                        .getErrorCode());
        assertEquals(ErrorCode.ORDER_NOT_ASSIGNABLE,
                assertThrows(AppException.class, () -> service().assignOrder(order.getId(),
                        new AssignOrderRequest(UUID.randomUUID(), null))).getErrorCode());

        // Reject PENDING
        when(orderRepository.saveAndFlush(order)).thenReturn(order);
        OrderResponse rejected = service().rejectOrder(order.getId(), new RejectOrderRequest("Thiếu giấy phép nhập khẩu"));
        assertEquals(OrderStatus.REJECTED, rejected.status());
        assertEquals("Thiếu giấy phép nhập khẩu", rejected.rejectReason());
        verify(notificationService).notify(eq(order.getCustomer().getUser().getId()), eq(NotificationType.STATUS_UPDATE),
                eq("Đơn " + order.getOrderCode() + " bị từ chối"), eq("Lý do: Thiếu giấy phép nhập khẩu"),
                eq(order.getId()), eq(null));

        // Assign only changed specialist on active DOC_PROCESSING order
        User oldSpec = user(UUID.randomUUID(), Role.TRANSPORT_SPECIALIST, UserStatus.ACTIVE);
        User newSpec = user(UUID.randomUUID(), Role.TRANSPORT_SPECIALIST, UserStatus.ACTIVE);
        User coord = user(UUID.randomUUID(), Role.FLEET_COORDINATOR, UserStatus.ACTIVE);
        order.setStatus(OrderStatus.DOC_PROCESSING);
        order.setSpecialist(oldSpec);
        order.setCoordinator(coord);

        when(userRepository.findById(newSpec.getId())).thenReturn(Optional.of(newSpec));
        when(userRepository.findById(coord.getId())).thenReturn(Optional.of(coord));
        OrderResponse assigned = service().assignOrder(order.getId(),
                new AssignOrderRequest(newSpec.getId(), coord.getId()));
        assertEquals(newSpec.getId(), assigned.specialist().id());
        assertNotNull(assigned.assignedAt());

        verify(notificationService).notify(eq(newSpec.getId()), eq(NotificationType.ORDER_UPDATE),
                anyString(), anyString(), eq(order.getId()), eq(null));
        // Existing coordinator was unchanged so no new assignment alert for coord
        verify(notificationService).notify(eq(newSpec.getId()), any(), any(), any(), any(), any());
    }

    private static User user(UUID id, Role role, UserStatus status) {
        User u = new User();
        u.setId(id);
        u.setFullName(role.name());
        u.setEmail(role.name().toLowerCase() + "." + id + "@umastar.local");
        u.setRole(role);
        u.setStatus(status);
        return u;
    }

    private static TransportOrder pendingOrder(int horseCount) {
        User custUser = user(UUID.randomUUID(), Role.CUSTOMER, UserStatus.ACTIVE);
        Customer customer = new Customer();
        customer.setId(UUID.randomUUID());
        customer.setUser(custUser);
        customer.setOrganizationName("CLB Test");

        Country vn = new Country();
        vn.setId(UUID.randomUUID());
        vn.setName("Vietnam");
        City hcm = new City();
        hcm.setId(UUID.randomUUID());
        hcm.setCountry(vn);
        hcm.setName("HCMC");

        Country jp = new Country();
        jp.setId(UUID.randomUUID());
        jp.setName("Japan");
        City tokyo = new City();
        tokyo.setId(UUID.randomUUID());
        tokyo.setCountry(jp);
        tokyo.setName("Tokyo");

        TransportOrder order = new TransportOrder();
        order.setId(UUID.randomUUID());
        order.setOrderCode("ORD-20261206-TEST01");
        order.setCustomer(customer);
        order.setOriginCountry(vn);
        order.setOriginCity(hcm);
        order.setDestCountry(jp);
        order.setDestCity(tokyo);
        order.setTransportType(TransportType.INTERNATIONAL);
        order.setStatus(OrderStatus.PENDING);
        order.setHorseCount(horseCount);

        for (int i = 0; i < horseCount; i++) {
            Horse h = new Horse();
            h.setId(UUID.randomUUID());
            h.setName("Horse " + (i + 1));
            OrderHorse oh = new OrderHorse();
            oh.setOrder(order);
            oh.setHorse(h);
            order.getOrderHorses().add(oh);
        }
        return order;
    }
}

