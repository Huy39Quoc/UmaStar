package umastar.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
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
import umastar.entity.TransportOrder;
import umastar.entity.User;
import umastar.enums.ApprovalStatus;
import umastar.enums.CustomerType;
import umastar.enums.DocType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.TransportType;
import umastar.enums.UserStatus;
import umastar.exception.ErrorCode;
import umastar.repository.CityRepository;
import umastar.repository.CountryRepository;
import umastar.repository.CustomerRepository;
import umastar.repository.HorseRepository;
import umastar.repository.LegalDocumentRepository;
import umastar.repository.TransportOrderRepository;
import umastar.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class LegalDocumentControllerIntegrationTest {

    @TempDir
    static Path tempUploadDir;

    @DynamicPropertySource
    static void useIsolatedLocalStorage(DynamicPropertyRegistry registry) {
        registry.add("app.storage.provider", () -> "local");
        registry.add("app.upload.dir", () -> tempUploadDir.toString());
    }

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
    void getOrderDocumentsEnforcesAuthRolesOwnershipAndChecklistCounts() throws Exception {
        mockMvc.perform(get("/api/v1/orders/{id}/documents", UUID.randomUUID()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        Customer cust1 = saveCustomer("doc.cust1@umastar.local", "CLB Hồ Sơ Một");
        Customer cust2 = saveCustomer("doc.cust2@umastar.local", "CLB Hồ Sơ Hai");
        User spec = saveUser("doc.spec@umastar.local", "Chuyên Viên A", Role.TRANSPORT_SPECIALIST);
        User mgr = saveUser("doc.mgr@umastar.local", "Quản Lý B", Role.LOGISTICS_MANAGER);
        User coord = saveUser("doc.coord@umastar.local", "Điều Phối C", Role.FLEET_COORDINATOR);

        String cust1Token = login(cust1.getUser().getEmail());
        String cust2Token = login(cust2.getUser().getEmail());
        String specToken = login(spec.getEmail());
        String mgrToken = login(mgr.getEmail());
        String coordToken = login(coord.getEmail());

        Country vn = saveCountry("DV", "VN Doc Test");
        Country jp = saveCountry("DJ", "JP Doc Test");
        City hcm = saveCity(vn, "HCMC Doc");
        City tokyo = saveCity(jp, "Tokyo Doc");

        Horse h1 = saveHorse(cust1, "Contrail", "666000000000001");
        Horse h2 = saveHorse(cust1, "Equinox", "666000000000002");

        TransportOrder order = new TransportOrder();
        order.setOrderCode("ORD-DOC-INT-1");
        order.setCustomer(cust1);
        order.setOriginCountry(vn);
        order.setOriginCity(hcm);
        order.setDestCountry(jp);
        order.setDestCity(tokyo);
        order.setTransportType(TransportType.INTERNATIONAL);
        order.setRequestedDeparture(Instant.now().plus(5, ChronoUnit.DAYS));
        order.setHorseCount(2);
        order.setStatus(OrderStatus.DOC_PROCESSING);
        order.setSpecialist(spec);
        order.setCoordinator(coord);
        order.setRequestedArrival(Instant.now().plus(8, ChronoUnit.DAYS));
        for (Horse h : List.of(h1, h2)) {
            OrderHorse oh = new OrderHorse();
            oh.setOrder(order);
            oh.setHorse(h);
            order.getOrderHorses().add(oh);
        }
        orderRepository.saveAndFlush(order);

        LegalDocument doc1 = new LegalDocument();
        doc1.setOrder(order);
        doc1.setHorse(h1);
        doc1.setDocType(DocType.HEALTH_CERT);
        doc1.setApprovalStatus(ApprovalStatus.APPROVED);
        doc1.setUploadedBy(cust1.getUser());
        doc1.setVerifiedBy(spec);

        LegalDocument doc2 = new LegalDocument();
        doc2.setOrder(order);
        doc2.setHorse(h1);
        doc2.setDocType(DocType.IMPORT_PERMIT);
        doc2.setApprovalStatus(ApprovalStatus.MISSING);

        LegalDocument doc3 = new LegalDocument();
        doc3.setOrder(order);
        doc3.setHorse(h2);
        doc3.setDocType(DocType.HEALTH_CERT);
        doc3.setApprovalStatus(ApprovalStatus.REJECTED);
        doc3.setRejectReason("Thiếu dấu mộc");
        doc3.setUploadedBy(cust1.getUser());
        doc3.setVerifiedBy(spec);

        legalDocumentRepository.saveAllAndFlush(List.of(doc1, doc2, doc3));

        // Coordinator cannot access legal documents checklist
        mockMvc.perform(get("/api/v1/orders/{id}/documents", order.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.FORBIDDEN.getCode()));

        // Other customer gets 404 ORDER_NOT_FOUND
        mockMvc.perform(get("/api/v1/orders/{id}/documents", order.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust2Token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.ORDER_NOT_FOUND.getCode()));

        // Owner, Specialist, Manager all get full grouped checklist
        for (String token : List.of(cust1Token, specToken, mgrToken)) {
            mockMvc.perform(get("/api/v1/orders/{id}/documents", order.getId())
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderCode").value("ORD-DOC-INT-1"))
                    .andExpect(jsonPath("$.totalCount").value(3))
                    .andExpect(jsonPath("$.approvedCount").value(1))
                    .andExpect(jsonPath("$.missingCount").value(1))
                    .andExpect(jsonPath("$.rejectedCount").value(1))
                    .andExpect(jsonPath("$.complete").value(false))
                    .andExpect(jsonPath("$.horses", hasSize(2)))
                    .andExpect(jsonPath("$.horses[0].missingDocTypes[0]").value("IMPORT_PERMIT"));
        }

        // Manager cannot upload or submit; other customer sees 404 DOCUMENT_NOT_FOUND
        MockMultipartFile validPdf = new MockMultipartFile(
                "file", "permit.pdf", "application/pdf", "%PDF-1.4\nok".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/v1/documents/{id}/upload", doc2.getId())
                        .file(validPdf)
                        .param("docNumber", "IMP-2026-01")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(multipart("/api/v1/documents/{id}/upload", doc2.getId())
                        .file(validPdf)
                        .param("docNumber", "IMP-2026-01")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust2Token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.DOCUMENT_NOT_FOUND.getCode()));

        // Validation: expiryDate before arrivalDate rejected with 400 DOCUMENT_INVALID_DATES
        LocalDate tomorrowUtc = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        mockMvc.perform(multipart("/api/v1/documents/{id}/upload", doc2.getId())
                        .file(validPdf)
                        .param("docNumber", "IMP-2026-01")
                        .param("expiryDate", tomorrowUtc.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.DOCUMENT_INVALID_DATES.getCode()));

        // Customer uploads valid MISSING document -> SUBMITTED + notifies Specialist
        LocalDate validIssue = LocalDate.now(ZoneOffset.UTC);
        LocalDate validExpiry = LocalDate.now(ZoneOffset.UTC).plusDays(30);
        mockMvc.perform(multipart("/api/v1/documents/{id}/upload", doc2.getId())
                        .file(validPdf)
                        .param("docNumber", "IMP-2026-01")
                        .param("issueDate", validIssue.toString())
                        .param("expiryDate", validExpiry.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalStatus").value("SUBMITTED"))
                .andExpect(jsonPath("$.docNumber").value("IMP-2026-01"))
                .andExpect(jsonPath("$.uploadedByName").value("CLB Hồ Sơ Một"))
                .andExpect(jsonPath("$.submittedAt").isNotEmpty());

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));

        // Customer cannot submit to agency; Specialist submits SUBMITTED -> UNDER_REVIEW
        mockMvc.perform(patch("/api/v1/documents/{id}/submit", doc2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "agency": "CUSTOMS", "agencyRefNo": "HQ-999" }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/documents/{id}/submit", doc2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "agency": "QUARANTINE_UNIT", "agencyRefNo": "KD-2026-888" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalStatus").value("UNDER_REVIEW"))
                .andExpect(jsonPath("$.agency").value("QUARANTINE_UNIT"))
                .andExpect(jsonPath("$.agencyRefNo").value("KD-2026-888"));

        // Specialist cannot re-submit an UNDER_REVIEW document -> 409
        mockMvc.perform(patch("/api/v1/documents/{id}/submit", doc2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "agency": "CUSTOMS", "agencyRefNo": "HQ-1000" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.DOCUMENT_INVALID_STATUS_TRANSITION.getCode()));

        // Specialist reminds Customer while doc3 is REJECTED; repeat within 24h returns 429
        mockMvc.perform(post("/api/v1/orders/{id}/documents/remind", order.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.missingCount").value(0))
                .andExpect(jsonPath("$.rejectedCount").value(1));

        mockMvc.perform(post("/api/v1/orders/{id}/documents/remind", order.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(ErrorCode.DOCUMENT_REMINDER_TOO_SOON.getCode()));

        // Customer cannot review; REJECTED requires rejectReason -> 400
        mockMvc.perform(patch("/api/v1/documents/{id}/review", doc2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "decision": "APPROVED" }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/documents/{id}/review", doc2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "decision": "REJECTED", "rejectReason": "  " }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.DOCUMENT_REJECT_REASON_REQUIRED.getCode()));

        // Reject doc2 -> REJECTED + order stays DOC_PROCESSING; re-upload clears old agency/agencyRefNo
        mockMvc.perform(patch("/api/v1/documents/{id}/review", doc2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "decision": "REJECTED", "rejectReason": "Thiếu bản công chứng" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.document.approvalStatus").value("REJECTED"))
                .andExpect(jsonPath("$.orderStatus").value("DOC_PROCESSING"));

        mockMvc.perform(multipart("/api/v1/documents/{id}/upload", doc2.getId())
                        .file(validPdf)
                        .param("docNumber", "IMP-2026-02")
                        .param("issueDate", validIssue.toString())
                        .param("expiryDate", validExpiry.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalStatus").value("SUBMITTED"))
                .andExpect(jsonPath("$.agency").isEmpty())
                .andExpect(jsonPath("$.agencyRefNo").isEmpty());

        mockMvc.perform(multipart("/api/v1/documents/{id}/upload", doc3.getId())
                        .file(validPdf)
                        .param("docNumber", "HC-2026-02")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalStatus").value("SUBMITTED"));

        for (UUID docId : List.of(doc2.getId(), doc3.getId())) {
            mockMvc.perform(patch("/api/v1/documents/{id}/submit", docId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "agency": "CUSTOMS", "agencyRefNo": "HQ-FINAL" }
                                    """))
                    .andExpect(status().isOk());
        }

        // Approve doc2 -> still DOC_PROCESSING; approve final doc3 -> READY + notifies Coordinator
        mockMvc.perform(patch("/api/v1/documents/{id}/review", doc2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "decision": "APPROVED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.document.approvalStatus").value("APPROVED"))
                .andExpect(jsonPath("$.orderStatus").value("DOC_PROCESSING"));

        mockMvc.perform(patch("/api/v1/documents/{id}/review", doc3.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "decision": "APPROVED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.document.approvalStatus").value("APPROVED"))
                .andExpect(jsonPath("$.orderStatus").value("READY"));

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));

        mockMvc.perform(post("/api/v1/orders/{id}/documents/remind", order.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.DOCUMENT_ORDER_NOT_PROCESSING.getCode()));
    }

    private Customer saveCustomer(String email, String orgName) {
        User u = saveUser(email, orgName, Role.CUSTOMER);
        Customer cust = new Customer();
        cust.setUser(u);
        cust.setOrganizationName(orgName);
        cust.setCustomerType(CustomerType.CLUB);
        return customerRepository.saveAndFlush(cust);
    }

    private User saveUser(String email, String fullName, Role role) {
        User u = new User();
        u.setFullName(fullName);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Password1"));
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        u.setEmailVerified(true);
        return userRepository.saveAndFlush(u);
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
