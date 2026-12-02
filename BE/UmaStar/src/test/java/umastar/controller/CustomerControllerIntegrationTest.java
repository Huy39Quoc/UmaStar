package umastar.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import umastar.entity.Country;
import umastar.entity.Customer;
import umastar.entity.User;
import umastar.enums.CustomerType;
import umastar.enums.Role;
import umastar.enums.UserStatus;
import umastar.exception.ErrorCode;
import umastar.repository.CountryRepository;
import umastar.repository.CustomerRepository;
import umastar.repository.UserRepository;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class CustomerControllerIntegrationTest {

    private static final Pattern ACCESS_TOKEN_PATTERN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private CountryRepository countryRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void customerProfileAndManagerSearchEnforceRolesValidationAndFilters() throws Exception {
        mockMvc.perform(get("/api/v1/customers/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        Country vn = saveCountry("CV", "Vietnam Cust Test", true);
        Country inactive = saveCountry("CI", "Inactive Cust Test", false);

        Customer cust1 = saveCustomer("cust1@umastar.local", "Nguyễn Văn Một", "CLB Thiên Mã", CustomerType.CLUB, null);
        Customer cust2 = saveCustomer("cust2@umastar.local", "Trần Thị Hai", "Trại Bạch Mã", CustomerType.INDIVIDUAL, vn);

        String cust1Token = login("cust1@umastar.local");
        String managerToken = createStaffAndLogin("mgr.cust@umastar.local", Role.LOGISTICS_MANAGER);

        // Manager cannot hit /customers/profile; Customer cannot hit /customers list or /{id}
        mockMvc.perform(get("/api/v1/customers/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.FORBIDDEN.getCode()));

        mockMvc.perform(get("/api/v1/customers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.FORBIDDEN.getCode()));

        // Customer reads own profile
        mockMvc.perform(get("/api/v1/customers/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cust1.getId().toString()))
                .andExpect(jsonPath("$.organizationName").value("CLB Thiên Mã"))
                .andExpect(jsonPath("$.country").isEmpty());

        // Validation: invalid taxCode (too short) and inactive country rejected
        mockMvc.perform(put("/api/v1/customers/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "organizationName": "CLB Thiên Mã", "taxCode": "12" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED.getCode()));

        mockMvc.perform(put("/api/v1/customers/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "organizationName": "CLB Thiên Mã", "countryId": "%s" }
                                """.formatted(inactive.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.COUNTRY_NOT_FOUND.getCode()));

        // Valid update with normalized taxCode and active country
        mockMvc.perform(put("/api/v1/customers/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "organizationName": "CLB Thiên Mã SG", "taxCode": "0312-999-888", "address": "Q7, TP.HCM", "countryId": "%s" }
                                """.formatted(vn.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.organizationName").value("CLB Thiên Mã SG"))
                .andExpect(jsonPath("$.taxCode").value("0312-999-888"))
                .andExpect(jsonPath("$.country.isoCode").value("CV"));

        // Manager searches by keyword (email/org/tax), type and countryId
        mockMvc.perform(get("/api/v1/customers")
                        .param("keyword", "0312-999")
                        .param("customerType", "CLUB")
                        .param("countryId", vn.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(cust1.getId().toString())))
                .andExpect(jsonPath("$.content[*].id", not(hasItem(cust2.getId().toString()))));

        mockMvc.perform(get("/api/v1/customers/{id}", cust2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("cust2@umastar.local"))
                .andExpect(jsonPath("$.country.isoCode").value("CV"));

        mockMvc.perform(get("/api/v1/customers/{id}", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.CUSTOMER_NOT_FOUND.getCode()));
    }

    private Country saveCountry(String iso, String name, boolean active) {
        Country c = new Country();
        c.setIsoCode(iso);
        c.setName(name);
        c.setActive(active);
        return countryRepository.saveAndFlush(c);
    }

    private Customer saveCustomer(String email, String fullName, String orgName, CustomerType type, Country country) {
        User u = new User();
        u.setFullName(fullName);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Password1"));
        u.setRole(Role.CUSTOMER);
        u.setStatus(UserStatus.ACTIVE);
        u.setEmailVerified(true);
        userRepository.saveAndFlush(u);

        Customer cust = new Customer();
        cust.setUser(u);
        cust.setOrganizationName(orgName);
        cust.setCustomerType(type);
        cust.setCountry(country);
        return customerRepository.saveAndFlush(cust);
    }

    private String createStaffAndLogin(String email, Role role) throws Exception {
        User u = new User();
        u.setFullName("Staff Tester");
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Password1"));
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        u.setEmailVerified(true);
        userRepository.saveAndFlush(u);
        return login(email);
    }

    private String login(String email) throws Exception {
        String json = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "password": "Password1" }
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Matcher matcher = ACCESS_TOKEN_PATTERN.matcher(json);
        assertTrue(matcher.find());
        return matcher.group(1);
    }
}

