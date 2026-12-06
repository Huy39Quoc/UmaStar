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
import umastar.enums.CustomerType;
import umastar.enums.DocType;
import umastar.enums.OrderStatus;
import umastar.enums.RequirementType;
import umastar.enums.Role;
import umastar.enums.TransportType;
import umastar.enums.UserStatus;
import umastar.exception.ErrorCode;
import umastar.repository.CityRepository;
import umastar.repository.CountryRepository;
import umastar.repository.CustomerRepository;
import umastar.repository.HorseRepository;
import umastar.repository.LegalDocumentRepository;
import umastar.repository.RegulationRepository;
import umastar.repository.TransportOrderRepository;
import umastar.repository.UserRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class OrderApprovalControllerIntegrationTest {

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
    private CityRepository cityRepository;
    @Autowired
    private HorseRepository horseRepository;
    @Autowired
    private RegulationRepository regulationRepository;
    @Autowired
    private TransportOrderRepository orderRepository;
    @Autowired
    private LegalDocumentRepository legalDocumentRepository;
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
    void approveRejectAndAssignEnforceRolesRegulationsDocsAndNotifications() throws Exception {
        Customer cust = saveCustomer("appr.cust@umastar.local", "CLB Duyệt Đơn");
        User mgr = saveStaff("appr.mgr@umastar.local", Role.LOGISTICS_MANAGER, UserStatus.ACTIVE);
        User spec1 = saveStaff("appr.spec1@umastar.local", Role.TRANSPORT_SPECIALIST, UserStatus.ACTIVE);
        User spec2 = saveStaff("appr.spec2@umastar.local", Role.TRANSPORT_SPECIALIST, UserStatus.ACTIVE);
        User coord = saveStaff("appr.coord@umastar.local", Role.FLEET_COORDINATOR, UserStatus.ACTIVE);

        String custToken = login(cust.getUser().getEmail());
        String mgrToken = login(mgr.getEmail());
        String spec1Token = login(spec1.getEmail());
        String spec2Token = login(spec2.getEmail());
        String coordToken = login(coord.getEmail());

        Country vn = saveCountry("AV", "VN Appr Test", true, false);
        Country jp = saveCountry("AJ", "JP Appr Test", false, true);
        Country sg = saveCountry("AS", "SG Appr Test", false, true);
        City hcm = saveCity(vn, "HCMC Appr");
        City tokyo = saveCity(jp, "Tokyo Appr");
        City singapore = saveCity(sg, "Singapore Appr");

        Regulation reg = new Regulation();
        reg.setCountry(jp);
        reg.setCity(tokyo);
        reg.setRequirementType(RequirementType.QUARANTINE);
        reg.setRequiredDocTypes(EnumSet.of(DocType.HEALTH_CERT, DocType.IMPORT_PERMIT));
        reg.setActive(true);
        reg.setUpdatedBy(spec1);
        regulationRepository.saveAndFlush(reg);

        Horse h1 = saveHorse(cust, "Almond Eye", "888000000000001");
        Horse h2 = saveHorse(cust, "Orfevre", "888000000000002");

        TransportOrder docOrder = savePendingOrder(cust, vn, hcm, jp, tokyo, "ORD-APPR-DOC", List.of(h1, h2));
        TransportOrder readyOrder = savePendingOrder(cust, vn, hcm, sg, singapore, "ORD-APPR-RDY", List.of(h1));
        TransportOrder rejectOrder = savePendingOrder(cust, vn, hcm, sg, singapore, "ORD-APPR-REJ", List.of(h1));

        // Customer cannot approve/reject/assign
        mockMvc.perform(post("/api/v1/orders/{id}/approve", docOrder.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "quotedPrice": 1500.00, "currency": "usd", "specialistId": "%s", "coordinatorId": "%s" }
                                """.formatted(spec1.getId(), coord.getId())))
                .andExpect(status().isForbidden());

        // Reject role mismatch on specialistId
        mockMvc.perform(post("/api/v1/orders/{id}/approve", docOrder.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "quotedPrice": 1500.00, "currency": "USD", "specialistId": "%s", "coordinatorId": "%s" }
                                """.formatted(coord.getId(), coord.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.ORDER_INVALID_ASSIGNEE.getCode()));

        // Approve order with 2 horses & 2 required docs -> DOC_PROCESSING + 4 MISSING documents + 3 notifications
        mockMvc.perform(post("/api/v1/orders/{id}/approve", docOrder.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "quotedPrice": 2500.50, "currency": " usd ", "specialistId": "%s", "coordinatorId": "%s" }
                                """.formatted(spec1.getId(), coord.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DOC_PROCESSING"))
                .andExpect(jsonPath("$.currency").value("USD"))
                .andExpect(jsonPath("$.specialist.id").value(spec1.getId().toString()))
                .andExpect(jsonPath("$.coordinator.id").value(coord.getId().toString()));

        List<LegalDocument> generated = legalDocumentRepository.findByOrderId(docOrder.getId());
        assertEquals(4, generated.size());
        assertTrue(generated.stream().allMatch(d -> d.getApprovalStatus() == ApprovalStatus.MISSING));

        // Approve order with no destination regulations -> directly READY
        mockMvc.perform(post("/api/v1/orders/{id}/approve", readyOrder.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "quotedPrice": 900.00, "currency": "USD", "specialistId": "%s", "coordinatorId": "%s" }
                                """.formatted(spec1.getId(), coord.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY"));
        assertEquals(0, legalDocumentRepository.findByOrderId(readyOrder.getId()).size());

        // Reject pending order -> REJECTED + cannot re-approve or assign
        mockMvc.perform(post("/api/v1/orders/{id}/reject", rejectOrder.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "reason": "Không đủ tải trọng tuyến bay" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectReason").value("Không đủ tải trọng tuyến bay"));

        mockMvc.perform(patch("/api/v1/orders/{id}/assign", rejectOrder.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "specialistId": "%s" }
                                """.formatted(spec2.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.ORDER_NOT_ASSIGNABLE.getCode()));

        // Re-assign specialist only on docOrder -> spec2 gets notified, spec1 & coord keep count 2
        mockMvc.perform(patch("/api/v1/orders/{id}/assign", docOrder.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "specialistId": "%s", "coordinatorId": "%s" }
                                """.formatted(spec2.getId(), coord.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specialist.id").value(spec2.getId().toString()));

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(3));
        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + spec1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(2));
        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + spec2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));
        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(2));
    }

    private Customer saveCustomer(String email, String orgName) {
        User u = saveStaff(email, Role.CUSTOMER, UserStatus.ACTIVE);
        Customer cust = new Customer();
        cust.setUser(u);
        cust.setOrganizationName(orgName);
        cust.setCustomerType(CustomerType.CLUB);
        return customerRepository.saveAndFlush(cust);
    }

    private User saveStaff(String email, Role role, UserStatus status) {
        User u = new User();
        u.setFullName(role.name());
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Password1"));
        u.setRole(role);
        u.setStatus(status);
        u.setEmailVerified(true);
        return userRepository.saveAndFlush(u);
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

    private City saveCity(Country country, String name) {
        City city = new City();
        city.setCountry(country);
        city.setName(name);
        city.setTimezone("UTC");
        city.setActive(true);
        return cityRepository.saveAndFlush(city);
    }

    private Horse saveHorse(Customer owner, String name, String microchip) {
        Horse h = new Horse();
        h.setCustomer(owner);
        h.setName(name);
        h.setMicrochipNo(microchip);
        return horseRepository.saveAndFlush(h);
    }

    private TransportOrder savePendingOrder(Customer cust, Country oc, City oCity, Country dc, City dCity,
                                            String code, List<Horse> horses) {
        TransportOrder order = new TransportOrder();
        order.setOrderCode(code);
        order.setCustomer(cust);
        order.setOriginCountry(oc);
        order.setOriginCity(oCity);
        order.setDestCountry(dc);
        order.setDestCity(dCity);
        order.setTransportType(TransportType.INTERNATIONAL);
        order.setRequestedDeparture(Instant.now().plus(5, ChronoUnit.DAYS));
        order.setHorseCount(horses.size());
        order.setStatus(OrderStatus.PENDING);
        for (Horse h : horses) {
            OrderHorse oh = new OrderHorse();
            oh.setOrder(order);
            oh.setHorse(h);
            order.getOrderHorses().add(oh);
        }
        return orderRepository.saveAndFlush(order);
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

