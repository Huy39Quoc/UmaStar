package umastar.controller;

import jakarta.persistence.EntityManager;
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
import umastar.entity.City;
import umastar.entity.Country;
import umastar.entity.Customer;
import umastar.entity.Horse;
import umastar.entity.OrderHorse;
import umastar.entity.TransportOrder;
import umastar.entity.User;
import umastar.enums.CustomerType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.TransportType;
import umastar.enums.UserStatus;
import umastar.exception.ErrorCode;
import umastar.repository.CityRepository;
import umastar.repository.CountryRepository;
import umastar.repository.CustomerRepository;
import umastar.repository.HorseRepository;
import umastar.repository.UserRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class HorseControllerIntegrationTest {

    private static final Pattern ACCESS_TOKEN_PATTERN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
    private static final Pattern ID_PATTERN = Pattern.compile("\"id\":\"([^\"]+)\"");

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private HorseRepository horseRepository;

    @Autowired
    private CountryRepository countryRepository;

    @Autowired
    private CityRepository cityRepository;

    @Autowired
    private EntityManager entityManager;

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
    void horseCrudEnforcesRolesOwnershipValidationAndOrderGuards() throws Exception {
        mockMvc.perform(get("/api/v1/horses"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        Customer cust1 = saveCustomer("horse.cust1@umastar.local", "CLB Kim Mã");
        Customer cust2 = saveCustomer("horse.cust2@umastar.local", "CLB Ngân Mã");

        String cust1Token = login("horse.cust1@umastar.local");
        String cust2Token = login("horse.cust2@umastar.local");
        String managerToken = createStaffAndLogin("horse.mgr@umastar.local", Role.LOGISTICS_MANAGER);
        String specialistToken = createStaffAndLogin("horse.spec@umastar.local", Role.TRANSPORT_SPECIALIST);
        String driverToken = createStaffAndLogin("horse.drv@umastar.local", Role.DRIVER);

        // Driver cannot access /horses; Manager cannot create horses
        mockMvc.perform(get("/api/v1/horses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.FORBIDDEN.getCode()));

        mockMvc.perform(post("/api/v1/horses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "Nope", "microchipNo": "111111111111111" }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.FORBIDDEN.getCode()));

        // Validation: bad microchip, future/old birthDate, out-of-range weightKg
        LocalDate tomorrowUtc = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        LocalDate tooOldUtc = LocalDate.now(ZoneOffset.UTC).minusYears(40).minusDays(1);

        mockMvc.perform(post("/api/v1/horses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Invalid Horse",
                                  "microchipNo": "12345",
                                  "birthDate": "%s",
                                  "weightKg": 99.99
                                }
                                """.formatted(tomorrowUtc)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED.getCode()))
                .andExpect(jsonPath("$.errors.microchipNo").exists())
                .andExpect(jsonPath("$.errors.birthDate").exists())
                .andExpect(jsonPath("$.errors.weightKg").exists());

        mockMvc.perform(post("/api/v1/horses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Too Old",
                                  "microchipNo": "111111111111111",
                                  "birthDate": "%s",
                                  "weightKg": 1000.01
                                }
                                """.formatted(tooOldUtc)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED.getCode()))
                .andExpect(jsonPath("$.errors.birthDate").exists())
                .andExpect(jsonPath("$.errors.weightKg").exists());

        // Customer 1 creates valid horse
        String createdJson = mockMvc.perform(post("/api/v1/horses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "  Equinox Star  ",
                                  "microchipNo": " 111222333444555 ",
                                  "passportNo": "  JP-2026-01  ",
                                  "breed": "Thoroughbred",
                                  "sex": "STALLION",
                                  "birthDate": "2020-03-23",
                                  "color": "   ",
                                  "weightKg": 495.50,
                                  "healthNotes": "Khỏe mạnh"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Equinox Star"))
                .andExpect(jsonPath("$.microchipNo").value("111222333444555"))
                .andExpect(jsonPath("$.passportNo").value("JP-2026-01"))
                .andExpect(jsonPath("$.color").isEmpty())
                .andExpect(jsonPath("$.customerId").value(cust1.getId().toString()))
                .andExpect(jsonPath("$.ownerName").value("CLB Kim Mã"))
                .andReturn().getResponse().getContentAsString();
        UUID horse1Id = extractId(createdJson);

        // Customer 2 cannot reuse the same microchip
        mockMvc.perform(post("/api/v1/horses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Clone",
                                  "microchipNo": "111222333444555"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.MICROCHIP_ALREADY_EXISTS.getCode()));

        // Customer 2 creates own horse
        Horse horse2 = saveHorse(cust2, "Do Deuce", "999888777666555");

        // Customer 1 cannot view/update/delete Customer 2's horse
        mockMvc.perform(get("/api/v1/horses/{id}", horse2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.HORSE_NOT_FOUND.getCode()));

        mockMvc.perform(put("/api/v1/horses/{id}", horse2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "Hijack", "microchipNo": "999888777666555" }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.HORSE_NOT_FOUND.getCode()));

        mockMvc.perform(delete("/api/v1/horses/{id}", horse2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.HORSE_NOT_FOUND.getCode()));

        // Customer 1 search ignores foreign customerId parameter
        mockMvc.perform(get("/api/v1/horses")
                        .param("customerId", cust2.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(horse1Id.toString())))
                .andExpect(jsonPath("$.content[*].id", not(hasItem(horse2.getId().toString()))));

        // Manager and Specialist can view all horses and filter by customerId / keyword / sex
        mockMvc.perform(get("/api/v1/horses")
                        .param("customerId", cust1.getId().toString())
                        .param("keyword", "JP-2026")
                        .param("sex", "STALLION")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(horse1Id.toString())))
                .andExpect(jsonPath("$.content[*].id", not(hasItem(horse2.getId().toString()))));

        mockMvc.perform(get("/api/v1/horses/{id}", horse2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Do Deuce"));

        // Owner updates own horse keeping same microchip
        mockMvc.perform(put("/api/v1/horses/{id}", horse1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Equinox Champion",
                                  "microchipNo": "111222333444555",
                                  "sex": "STALLION",
                                  "weightKg": 500.00
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Equinox Champion"))
                .andExpect(jsonPath("$.weightKg").value(500.0));

        // Delete blocked if horse is in active order vs historical completed order, allowed when unused
        Horse activeHorse = saveHorse(cust1, "Active Runner", "555555555555551");
        Horse completedHorse = saveHorse(cust1, "Retired Runner", "555555555555552");

        Country vn = saveCountry("HV", "VN Horse Test");
        City hcm = saveCity(vn, "HCMC Horse Test");
        attachOrder(cust1, activeHorse, vn, hcm, "ORD-ACT-1", OrderStatus.PENDING);
        attachOrder(cust1, completedHorse, vn, hcm, "ORD-CMP-1", OrderStatus.COMPLETED);

        mockMvc.perform(delete("/api/v1/horses/{id}", activeHorse.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.HORSE_IN_ACTIVE_ORDER.getCode()));

        mockMvc.perform(delete("/api/v1/horses/{id}", completedHorse.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.RESOURCE_IN_USE.getCode()));

        mockMvc.perform(delete("/api/v1/horses/{id}", horse1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/horses/{id}", horse1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.HORSE_NOT_FOUND.getCode()));
    }

    private Customer saveCustomer(String email, String orgName) {
        User u = new User();
        u.setFullName(orgName);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Password1"));
        u.setRole(Role.CUSTOMER);
        u.setStatus(UserStatus.ACTIVE);
        u.setEmailVerified(true);
        userRepository.saveAndFlush(u);

        Customer cust = new Customer();
        cust.setUser(u);
        cust.setOrganizationName(orgName);
        cust.setCustomerType(CustomerType.CLUB);
        return customerRepository.saveAndFlush(cust);
    }

    private Horse saveHorse(Customer customer, String name, String microchip) {
        Horse h = new Horse();
        h.setCustomer(customer);
        h.setName(name);
        h.setMicrochipNo(microchip);
        return horseRepository.saveAndFlush(h);
    }

    private Country saveCountry(String iso, String name) {
        Country c = new Country();
        c.setIsoCode(iso);
        c.setName(name);
        c.setActive(true);
        return countryRepository.saveAndFlush(c);
    }

    private City saveCity(Country country, String name) {
        City city = new City();
        city.setCountry(country);
        city.setName(name);
        city.setTimezone("Asia/Ho_Chi_Minh");
        city.setActive(true);
        return cityRepository.saveAndFlush(city);
    }

    private void attachOrder(Customer customer, Horse horse, Country country, City city,
                             String code, OrderStatus status) {
        TransportOrder order = new TransportOrder();
        order.setOrderCode(code);
        order.setCustomer(customer);
        order.setOriginCountry(country);
        order.setOriginCity(city);
        order.setDestCountry(country);
        order.setDestCity(city);
        order.setTransportType(TransportType.DOMESTIC);
        order.setRequestedDeparture(Instant.now().plus(3, ChronoUnit.DAYS));
        order.setHorseCount(1);
        order.setStatus(status);
        entityManager.persist(order);

        OrderHorse orderHorse = new OrderHorse();
        orderHorse.setOrder(order);
        orderHorse.setHorse(horse);
        entityManager.persist(orderHorse);
        entityManager.flush();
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

    private static UUID extractId(String json) {
        Matcher matcher = ID_PATTERN.matcher(json);
        assertTrue(matcher.find());
        return UUID.fromString(matcher.group(1));
    }
}

