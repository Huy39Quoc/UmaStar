package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.request.UpdateCustomerProfileRequest;
import umastar.dto.response.CountryResponse;
import umastar.dto.response.CustomerResponse;
import umastar.entity.Country;
import umastar.entity.Customer;
import umastar.entity.User;

/** Chuyển đổi Entity ↔ DTO cho hồ sơ khách hàng. */
@Component
public class CustomerMapper {

    private final CountryMapper countryMapper;

    public CustomerMapper(CountryMapper countryMapper) {
        this.countryMapper = countryMapper;
    }

    public CustomerResponse toCustomerResponse(Customer customer) {
        User user = customer.getUser();
        Country country = customer.getCountry();
        CountryResponse countryResponse = country == null ? null : countryMapper.toCountryResponse(country);
        return new CustomerResponse(
                customer.getId(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                customer.getOrganizationName(),
                customer.getCustomerType(),
                customer.getTaxCode(),
                customer.getAddress(),
                countryResponse,
                customer.getCreatedAt(),
                customer.getUpdatedAt()
        );
    }

    /** Ghi đè các trường hồ sơ; {@code country} do service tra cứu và kiểm tra trước (null = xóa quốc gia). */
    public void updateCustomer(Customer customer, UpdateCustomerProfileRequest request, Country country) {
        customer.setOrganizationName(request.organizationName());
        customer.setTaxCode(request.taxCode());
        customer.setAddress(request.address());
        customer.setCountry(country);
    }
}
