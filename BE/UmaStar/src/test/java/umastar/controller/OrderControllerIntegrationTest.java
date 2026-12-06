package umastar.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import umastar.config.CloudinaryProperties;
import umastar.config.OrderProperties;
import umastar.entity.City;
import umastar.entity.Country;
import umastar.entity.Customer;
import umastar.entity.Horse;
import umastar.entity.TransportOrder;
import umastar.entity.User;
import umastar.enums.CustomerType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.UserStatus;
import umastar.exception.ErrorCode;
import umastar.repository.CityRepository;
import umastar.repository.CountryRepository;
import umastar.repository.CustomerRepository;
import umastar.repository.HorseRepository;
import umastar.repository.TransportOrderRepository;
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
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class OrderControllerIntegrationTest {

    private static final Pattern ACCESS_TOKEN_PATTERN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
    private static final Pattern ID_PATTERN = Pattern.compile("\"id\":\"([^\"]+)\"");

    @Autowired
    private WebApplicationContext webApplicationContext;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private CountryRepository countryRepository;
    @Autowired
    private CityRepository cityRepository;
    @Autowired
    private HorseRepository horseRepository;
    @Autowired
    private TransportOrderRepository orderRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private CloudinaryProperties cloudinaryProperties;
    @Autowired
    private OrderProperties orderProperties;
    @Value("${app.storage.provider:local}")
    private String storageProvider;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void orderCreateSearchAndGetEnforceRolesValidationConflictAndIsolation() throws Exception {
        mockMvc.perform(get("/api/v1/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        Customer cust1 = saveCustomer("order.cust1@umastar.local", "CLB Đơn Một");
        Customer cust2 = saveCustomer("order.cust2@umastar.local", "CLB Đơn Hai");
        String cust1Token = login("order.cust1@umastar.local");
        String cust2Token = login("order.cust2@umastar.local");
        String mgrToken = createStaffAndLogin("order.mgr@umastar.local", Role.LOGISTICS_MANAGER);
        String driverToken = createStaffAndLogin("order.drv@umastar.local", Role.DRIVER);

        Country home = saveCountry("OH", "Home Order Country", true, false);
        Country partner = saveCountry("OJ", "Partner Order Country", false, true);
        City hcm = saveCity(home, "HCMC Order Test", "Asia/Ho_Chi_Minh");
        City hn = saveCity(home, "Hanoi Order Test", "Asia/Ho_Chi_Minh");
        City tokyo = saveCity(partner, "Tokyo Order Test", "Asia/Tokyo");

        Horse h1 = saveHorse(cust1, "Kitasan Black", "777000000000001");
        Horse h2 = saveHorse(cust2, "Special Week", "777000000000002");

        // Driver cannot list orders; Manager cannot create orders
        mockMvc.perform(get("/api/v1/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.FORBIDDEN.getCode()));

        String validPhoto = sampleValidImageUrl();
        Instant dep = Instant.now().plus(orderProperties.getMinAdvanceDays() + 2L, ChronoUnit.DAYS)
                .truncatedTo(ChronoUnit.SECONDS);
        Instant arr = dep.plus(2, ChronoUnit.DAYS);

        mockMvc.perform(post("/api/v1/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderPayload(home.getId(), hcm.getId(), home.getId(), hn.getId(), dep, arr, h1.getId(),
                                validPhoto)))
                .andExpect(status().isForbidden());

        // Validation: external non-system photo URL rejected
        mockMvc.perform(post("/api/v1/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderPayload(home.getId(), hcm.getId(), home.getId(), hn.getId(), dep, arr, h1.getId(),
                                "https://evil.example.com/horse.jpg")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.ORDER_INVALID_PHOTO_URL.getCode()));

        // Create DOMESTIC order
        String domJson = mockMvc.perform(post("/api/v1/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderPayload(home.getId(), hcm.getId(), home.getId(), hn.getId(), dep, arr, h1.getId(),
                                validPhoto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderCode", startsWith("ORD-")))
                .andExpect(jsonPath("$.transportType").value("DOMESTIC"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.horseCount").value(1))
                .andExpect(jsonPath("$.horses[0].horseId").value(h1.getId().toString()))
                .andExpect(jsonPath("$.horses[0].preTransportPhotoUrls[0]").value(validPhoto))
                .andReturn().getResponse().getContentAsString();
        UUID domOrderId = extractId(domJson);

        // Overlapping schedule for the same horse rejected
        mockMvc.perform(post("/api/v1/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderPayload(home.getId(), hcm.getId(), partner.getId(), tokyo.getId(),
                                dep.plus(1, ChronoUnit.DAYS), arr.plus(1, ChronoUnit.DAYS), h1.getId(), validPhoto)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.ORDER_HORSE_SCHEDULE_CONFLICT.getCode()));

        // Non-overlapping INTERNATIONAL order for Customer 2 succeeds
        Instant dep2 = arr.plus(5, ChronoUnit.DAYS);
        String intlJson = mockMvc.perform(post("/api/v1/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderPayload(home.getId(), hcm.getId(), partner.getId(), tokyo.getId(),
                                dep2, dep2.plus(3, ChronoUnit.DAYS), h2.getId(), validPhoto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transportType").value("INTERNATIONAL"))
                .andReturn().getResponse().getContentAsString();
        UUID intlOrderId = extractId(intlJson);

        // Customer 1 cannot read Customer 2's order; search ignores foreign customerId
        mockMvc.perform(get("/api/v1/orders/{id}", intlOrderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.ORDER_NOT_FOUND.getCode()));

        mockMvc.perform(get("/api/v1/orders")
                        .param("customerId", cust2.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(domOrderId.toString())))
                .andExpect(jsonPath("$.content[*].id", not(hasItem(intlOrderId.toString()))));

        // Manager searches by keyword (horse microchip), transportType, and date range
        LocalDate depDateUtc = LocalDate.ofInstant(dep, ZoneOffset.UTC);
        mockMvc.perform(get("/api/v1/orders")
                        .param("transportType", "DOMESTIC")
                        .param("departureFrom", depDateUtc.toString())
                        .param("departureTo", depDateUtc.toString())
                        .param("keyword", "777000000000001")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(domOrderId.toString())))
                .andExpect(jsonPath("$.content[*].id", not(hasItem(intlOrderId.toString()))));

        mockMvc.perform(get("/api/v1/orders/{id}", intlOrderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horses[0].microchipNo").value("777000000000002"));

        // Customer 1 updates own PENDING order (same horse excluded from self-conflict, switches to INTERNATIONAL)
        Horse h1b = saveHorse(cust1, "Gold Ship", "777000000000003");
        mockMvc.perform(put("/api/v1/orders/{id}", domOrderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderPayload(home.getId(), hcm.getId(), partner.getId(), tokyo.getId(),
                                dep, arr, h1b.getId(), validPhoto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transportType").value("INTERNATIONAL"))
                .andExpect(jsonPath("$.horses[0].horseId").value(h1b.getId().toString()));

        // Customer 2 cannot update Customer 1's order
        mockMvc.perform(put("/api/v1/orders/{id}", domOrderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderPayload(home.getId(), hcm.getId(), home.getId(), hn.getId(),
                                dep, arr, h2.getId(), validPhoto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.ORDER_NOT_FOUND.getCode()));

        // Non-PENDING order cannot be edited; READY cannot be cancelled by Customer; Manager cancel notifies Customer
        TransportOrder cust1Order = orderRepository.findById(domOrderId).orElseThrow();
        cust1Order.setStatus(OrderStatus.READY);
        orderRepository.saveAndFlush(cust1Order);

        mockMvc.perform(put("/api/v1/orders/{id}", domOrderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderPayload(home.getId(), hcm.getId(), home.getId(), hn.getId(),
                                dep, arr, h1b.getId(), validPhoto)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.ORDER_NOT_EDITABLE.getCode()));

        mockMvc.perform(post("/api/v1/orders/{id}/cancel", domOrderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "reason": "Đổi ý" }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.ORDER_CANCEL_NOT_ALLOWED.getCode()));

        mockMvc.perform(post("/api/v1/orders/{id}/cancel", domOrderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "reason": "Tạm hoãn tuyến bay" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelReason").value("Tạm hoãn tuyến bay"));

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));

        // Cancelling again from terminal CANCELLED returns 409; Customer cancels own PENDING intlOrderId
        mockMvc.perform(post("/api/v1/orders/{id}/cancel", domOrderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "reason": "Lần 2" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.ORDER_INVALID_STATUS_TRANSITION.getCode()));

        mockMvc.perform(post("/api/v1/orders/{id}/cancel", intlOrderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "reason": "Khách tự hủy" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    private String sampleValidImageUrl() {
        String id = UUID.randomUUID().toString();
        if ("cloudinary".equalsIgnoreCase(storageProvider)) {
            String cloud = cloudinaryProperties.getCloudName().trim();
            String folder = cloudinaryProperties.getFolder() == null || cloudinaryProperties.getFolder().isBlank()
                    ? "umastar" : cloudinaryProperties.getFolder().trim();
            return "https://res.cloudinary.com/" + cloud + "/image/upload/v1/" + folder + "/images/2026/12/" + id + ".jpg";
        }
        return "images/2026/12/" + id + ".jpg";
    }

    private static String orderPayload(UUID origCountry, UUID origCity, UUID destCountry, UUID destCity,
                                       Instant dep, Instant arr, UUID horseId, String photoUrl) {
        return """
                {
                  "originCountryId": "%s",
                  "originCityId": "%s",
                  "originAddress": "Trại đi",
                  "destCountryId": "%s",
                  "destCityId": "%s",
                  "destAddress": "Trại đến",
                  "requestedDeparture": "%s",
                  "requestedArrival": "%s",
                  "specialRequirements": "Điều hòa ổn định",
                  "horses": [
                    {
                      "horseId": "%s",
                      "preTransportNote": "Khỏe mạnh",
                      "specialNote": "Không căng thẳng",
                      "preTransportPhotoUrls": ["%s"]
                    }
                  ]
                }
                """.formatted(origCountry, origCity, destCountry, destCity, dep, arr, horseId, photoUrl);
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

    private Country saveCountry(String iso, String name, boolean home, boolean partner) {
        Country c = new Country();
        c.setIsoCode(iso);
        c.setName(name);
        c.setHomeCountry(home);
        c.setPartner(partner);
        c.setActive(true);
        return countryRepository.saveAndFlush(c);
    }

    private City saveCity(Country country, String name, String timezone) {
        City city = new City();
        city.setCountry(country);
        city.setName(name);
        city.setTimezone(timezone);
        city.setActive(true);
        return cityRepository.saveAndFlush(city);
    }

    private Horse saveHorse(Customer customer, String name, String microchip) {
        Horse h = new Horse();
        h.setCustomer(customer);
        h.setName(name);
        h.setMicrochipNo(microchip);
        return horseRepository.saveAndFlush(h);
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

