package umastar.service.impl;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.request.UpdateCustomerProfileRequest;
import umastar.dto.response.CustomerResponse;
import umastar.dto.response.PageResponse;
import umastar.entity.Country;
import umastar.entity.Customer;
import umastar.entity.User;
import umastar.enums.CustomerType;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.CustomerMapper;
import umastar.repository.CountryRepository;
import umastar.repository.CustomerRepository;
import umastar.service.CustomerService;
import umastar.util.InputNormalizer;
import umastar.util.PageableFactory;
import umastar.util.SqlLike;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class CustomerServiceImpl implements CustomerService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("organizationName", "customerType", "createdAt");

    private final CustomerRepository customerRepository;
    private final CountryRepository countryRepository;
    private final CustomerMapper customerMapper;

    public CustomerServiceImpl(CustomerRepository customerRepository,
                               CountryRepository countryRepository,
                               CustomerMapper customerMapper) {
        this.customerRepository = customerRepository;
        this.countryRepository = countryRepository;
        this.customerMapper = customerMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse getMyProfile(UUID userId) {
        return customerMapper.toCustomerResponse(findCustomerByUserOrThrow(userId));
    }

    /** Mọi kiểm tra (hồ sơ, quốc gia) chạy TRƯỚC khi gán dữ liệu, nên khi báo lỗi thì hồ sơ không bị đổi dở. */
    @Override
    @Transactional
    public CustomerResponse updateMyProfile(UUID userId, UpdateCustomerProfileRequest request) {
        Customer customer = findCustomerByUserOrThrow(userId);
        Country country = resolveCountry(request.countryId(), customer.getCountry());

        customerMapper.updateCustomer(customer, request, country);
        return customerMapper.toCustomerResponse(customerRepository.saveAndFlush(customer));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> searchCustomers(String keyword, CustomerType customerType, UUID countryId,
                                                          Integer page, Integer size, String sort) {
        Pageable pageable = PageableFactory.of(
                page, size, sort, ALLOWED_SORT_FIELDS, Sort.by(Sort.Direction.ASC, "organizationName"));
        Page<Customer> result = customerRepository.findAll(buildSearchSpec(keyword, customerType, countryId), pageable);
        return PageResponse.from(result, customerMapper::toCustomerResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse getCustomer(UUID customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new AppException(ErrorCode.CUSTOMER_NOT_FOUND));
        return customerMapper.toCustomerResponse(customer);
    }

    private Customer findCustomerByUserOrThrow(UUID userId) {
        return customerRepository.findByUserId(userId)
                .orElseThrow(() -> new AppException(ErrorCode.CUSTOMER_NOT_FOUND));
    }

    /**
     * Tra cứu quốc gia khách chọn. Không chọn (null) thì xóa quốc gia. Quốc gia đã ngừng hoạt động chỉ được giữ lại
     * khi đó chính là quốc gia hiện tại của khách (để sửa các trường khác mà không bị chặn).
     */
    private Country resolveCountry(UUID countryId, Country current) {
        if (countryId == null) {
            return null;
        }
        Country country = countryRepository.findById(countryId)
                .orElseThrow(() -> new AppException(ErrorCode.COUNTRY_NOT_FOUND));
        boolean keepingCurrent = current != null && countryId.equals(current.getId());
        if (!country.isActive() && !keepingCurrent) {
            throw new AppException(ErrorCode.COUNTRY_NOT_FOUND, "Quốc gia này hiện không còn hoạt động");
        }
        return country;
    }

    private static Specification<Customer> buildSearchSpec(String keyword, CustomerType customerType, UUID countryId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (customerType != null) {
                predicates.add(cb.equal(root.get("customerType"), customerType));
            }
            if (countryId != null) {
                predicates.add(cb.equal(root.get("country").get("id"), countryId));
            }
            String cleanKeyword = InputNormalizer.blankToNull(keyword);
            if (cleanKeyword != null) {
                String pattern = SqlLike.contains(cleanKeyword);
                Join<Customer, User> user = root.join("user");
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("organizationName")), pattern, SqlLike.ESCAPE),
                        cb.like(cb.lower(root.get("taxCode")), pattern, SqlLike.ESCAPE),
                        cb.like(cb.lower(user.get("fullName")), pattern, SqlLike.ESCAPE),
                        cb.like(cb.lower(user.get("email")), pattern, SqlLike.ESCAPE)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
