package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import umastar.dto.request.CreateHorseRequest;
import umastar.dto.request.UpdateHorseRequest;
import umastar.dto.response.HorseResponse;
import umastar.dto.response.PageResponse;
import umastar.entity.Customer;
import umastar.entity.Horse;
import umastar.entity.User;
import umastar.enums.HorseSex;
import umastar.enums.Role;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.HorseMapper;
import umastar.repository.CustomerRepository;
import umastar.repository.HorseRepository;
import umastar.repository.OrderHorseRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HorseServiceImplTest {

    @Mock
    private HorseRepository horseRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private OrderHorseRepository orderHorseRepository;

    private HorseServiceImpl service() {
        return new HorseServiceImpl(horseRepository, customerRepository, orderHorseRepository, new HorseMapper());
    }

    @Test
    @SuppressWarnings("unchecked")
    void searchHorsesScopesCustomerAndAllowsStaffFilter() {
        UUID custUserId = UUID.randomUUID();
        Customer cust = customer(UUID.randomUUID(), custUserId, "CLB A");
        Horse h = horse(UUID.randomUUID(), cust, "Thunder", "123456789012345");
        Page<Horse> page = new PageImpl<>(List.of(h));

        when(customerRepository.findByUserId(custUserId)).thenReturn(Optional.of(cust));
        when(horseRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

        PageResponse<HorseResponse> custRes = service().searchHorses(
                custUserId, Role.CUSTOMER, "Thunder", HorseSex.STALLION, UUID.randomUUID(), 0, 10, null);
        assertEquals(1, custRes.content().size());
        assertEquals("CLB A", custRes.content().get(0).ownerName());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(horseRepository).findAll(any(Specification.class), pageableCaptor.capture());
        assertEquals("name: ASC", pageableCaptor.getValue().getSort().toString());
    }

    @Test
    void getHorseEnforcesCustomerOwnershipButAllowsLogisticsManager() {
        UUID ownerUserId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        Customer owner = customer(UUID.randomUUID(), ownerUserId, "CLB A");
        Customer other = customer(UUID.randomUUID(), otherUserId, "CLB B");
        UUID horseId = UUID.randomUUID();
        Horse h = horse(horseId, owner, "Shadow", "123456789012345");

        when(horseRepository.findWithCustomerById(horseId)).thenReturn(Optional.of(h));
        when(customerRepository.findByUserId(ownerUserId)).thenReturn(Optional.of(owner));
        when(customerRepository.findByUserId(otherUserId)).thenReturn(Optional.of(other));

        assertEquals("Shadow", service().getHorse(ownerUserId, Role.CUSTOMER, horseId).name());
        assertEquals("Shadow", service().getHorse(UUID.randomUUID(), Role.LOGISTICS_MANAGER, horseId).name());

        AppException ex = assertThrows(AppException.class,
                () -> service().getHorse(otherUserId, Role.CUSTOMER, horseId));
        assertEquals(ErrorCode.HORSE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void createAndUpdateHorseRejectDuplicateMicrochip() {
        UUID userId = UUID.randomUUID();
        Customer owner = customer(UUID.randomUUID(), userId, "CLB A");
        when(customerRepository.findByUserId(userId)).thenReturn(Optional.of(owner));

        CreateHorseRequest createReq = new CreateHorseRequest(
                "Gold Ship", "123456789012345", "PP-1", "Thoroughbred",
                HorseSex.STALLION, LocalDate.of(2020, 3, 6), "Grey", new BigDecimal("505.50"), "Healthy");

        when(horseRepository.existsByMicrochipNo("123456789012345")).thenReturn(true);
        AppException dupCreate = assertThrows(AppException.class, () -> service().createHorse(userId, createReq));
        assertEquals(ErrorCode.MICROCHIP_ALREADY_EXISTS, dupCreate.getErrorCode());

        UUID horseId = UUID.randomUUID();
        Horse existing = horse(horseId, owner, "Old", "123456789012345");
        when(horseRepository.findWithCustomerById(horseId)).thenReturn(Optional.of(existing));
        when(horseRepository.existsByMicrochipNoAndIdNot("999999999999999", horseId)).thenReturn(true);

        UpdateHorseRequest updateReq = new UpdateHorseRequest(
                "New", "999999999999999", null, null, null, null, null, null, null);
        AppException dupUpdate = assertThrows(AppException.class,
                () -> service().updateHorse(userId, horseId, updateReq));
        assertEquals(ErrorCode.MICROCHIP_ALREADY_EXISTS, dupUpdate.getErrorCode());

        when(horseRepository.existsByMicrochipNoAndIdNot("123456789012345", horseId)).thenReturn(false);
        when(horseRepository.saveAndFlush(existing)).thenReturn(existing);
        HorseResponse updated = service().updateHorse(userId, horseId, new UpdateHorseRequest(
                "Updated Name", "123456789012345", "PP-2", "Arabian",
                HorseSex.MARE, LocalDate.of(2021, 1, 1), "Bay", new BigDecimal("480.00"), "Fit"));
        assertEquals("Updated Name", updated.name());
        assertEquals(HorseSex.MARE, updated.sex());
    }

    @Test
    void deleteHorseGuardsActiveAndHistoricalOrders() {
        UUID userId = UUID.randomUUID();
        Customer owner = customer(UUID.randomUUID(), userId, "CLB A");
        UUID horseId = UUID.randomUUID();
        Horse h = horse(horseId, owner, "Comet", "123456789012345");

        when(customerRepository.findByUserId(userId)).thenReturn(Optional.of(owner));
        when(horseRepository.findWithCustomerById(horseId)).thenReturn(Optional.of(h));

        when(orderHorseRepository.existsByHorseIdAndOrderStatusIn(eq(horseId), eq(HorseServiceImpl.ACTIVE_ORDER_STATUSES)))
                .thenReturn(true);
        AppException activeEx = assertThrows(AppException.class, () -> service().deleteHorse(userId, horseId));
        assertEquals(ErrorCode.HORSE_IN_ACTIVE_ORDER, activeEx.getErrorCode());

        when(orderHorseRepository.existsByHorseIdAndOrderStatusIn(eq(horseId), eq(HorseServiceImpl.ACTIVE_ORDER_STATUSES)))
                .thenReturn(false);
        when(orderHorseRepository.existsByHorseId(horseId)).thenReturn(true);
        AppException historyEx = assertThrows(AppException.class, () -> service().deleteHorse(userId, horseId));
        assertEquals(ErrorCode.RESOURCE_IN_USE, historyEx.getErrorCode());

        when(orderHorseRepository.existsByHorseId(horseId)).thenReturn(false);
        service().deleteHorse(userId, horseId);
        verify(horseRepository).delete(h);
        verify(horseRepository).flush();
    }

    private static Customer customer(UUID customerId, UUID userId, String orgName) {
        User u = new User();
        u.setId(userId);
        u.setFullName("Owner");
        u.setRole(Role.CUSTOMER);

        Customer c = new Customer();
        c.setId(customerId);
        c.setUser(u);
        c.setOrganizationName(orgName);
        return c;
    }

    private static Horse horse(UUID horseId, Customer customer, String name, String microchip) {
        Horse h = new Horse();
        h.setId(horseId);
        h.setCustomer(customer);
        h.setName(name);
        h.setMicrochipNo(microchip);
        return h;
    }
}

