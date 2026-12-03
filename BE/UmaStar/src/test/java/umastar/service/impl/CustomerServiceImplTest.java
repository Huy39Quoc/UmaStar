package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.dto.request.UpdateCustomerProfileRequest;
import umastar.dto.response.CustomerResponse;
import umastar.entity.Country;
import umastar.entity.Customer;
import umastar.entity.User;
import umastar.enums.CustomerType;
import umastar.enums.Role;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.CountryMapper;
import umastar.mapper.CustomerMapper;
import umastar.repository.CountryRepository;
import umastar.repository.CustomerRepository;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceImplTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CountryRepository countryRepository;

    private CustomerServiceImpl service() {
        return new CustomerServiceImpl(customerRepository, countryRepository, new CustomerMapper(new CountryMapper()));
    }

    @Test
    void getMyProfileAndGetCustomerReturnResponseOrThrowNotFound() {
        UUID userId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        Customer customer = sampleCustomer(customerId, userId, null);

        when(customerRepository.findByUserId(userId)).thenReturn(Optional.of(customer));
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));

        CustomerResponse mine = service().getMyProfile(userId);
        assertEquals(customerId, mine.id());
        assertEquals("CLB Mẫu", mine.organizationName());
        assertNull(mine.country());

        CustomerResponse byId = service().getCustomer(customerId);
        assertEquals(userId, byId.userId());

        UUID missingId = UUID.randomUUID();
        when(customerRepository.findByUserId(missingId)).thenReturn(Optional.empty());
        AppException ex = assertThrows(AppException.class, () -> service().getMyProfile(missingId));
        assertEquals(ErrorCode.CUSTOMER_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void updateMyProfileRejectsNewInactiveCountryButAllowsKeepingCurrentOrClearing() {
        UUID userId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID currentCountryId = UUID.randomUUID();
        UUID newInactiveCountryId = UUID.randomUUID();

        Country currentInactive = country(currentCountryId, "VN", "Vietnam", false);
        Country newInactive = country(newInactiveCountryId, "JP", "Japan", false);
        Customer customer = sampleCustomer(customerId, userId, currentInactive);

        when(customerRepository.findByUserId(userId)).thenReturn(Optional.of(customer));
        when(countryRepository.findById(newInactiveCountryId)).thenReturn(Optional.of(newInactive));

        AppException inactiveEx = assertThrows(AppException.class, () -> service().updateMyProfile(userId,
                new UpdateCustomerProfileRequest("CLB Mới", "ab-1234", "Hà Nội", newInactiveCountryId)));
        assertEquals(ErrorCode.COUNTRY_NOT_FOUND, inactiveEx.getErrorCode());

        when(countryRepository.findById(currentCountryId)).thenReturn(Optional.of(currentInactive));
        when(customerRepository.saveAndFlush(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        CustomerResponse kept = service().updateMyProfile(userId,
                new UpdateCustomerProfileRequest("CLB Giữ Nước Cũ", " vn-9999 ", "  ", currentCountryId));
        assertEquals("VN-9999", kept.taxCode());
        assertNull(kept.address());
        assertNotNull(kept.country());
        assertEquals(currentCountryId, kept.country().id());

        CustomerResponse cleared = service().updateMyProfile(userId,
                new UpdateCustomerProfileRequest("CLB Xóa Nước", null, null, null));
        assertNull(cleared.country());
        assertNull(cleared.taxCode());
    }

    private static Customer sampleCustomer(UUID customerId, UUID userId, Country country) {
        User u = new User();
        u.setId(userId);
        u.setFullName("Khách A");
        u.setEmail("a@umastar.local");
        u.setRole(Role.CUSTOMER);

        Customer c = new Customer();
        c.setId(customerId);
        c.setUser(u);
        c.setOrganizationName("CLB Mẫu");
        c.setCustomerType(CustomerType.CLUB);
        c.setCountry(country);
        return c;
    }

    private static Country country(UUID id, String iso, String name, boolean active) {
        Country c = new Country();
        c.setId(id);
        c.setIsoCode(iso);
        c.setName(name);
        c.setActive(active);
        return c;
    }
}

