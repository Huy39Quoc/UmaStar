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
import umastar.entity.User;
import umastar.enums.Role;
import umastar.enums.UserStatus;
import umastar.exception.ErrorCode;
import umastar.repository.CityRepository;
import umastar.repository.CountryRepository;
import umastar.repository.UserRepository;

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
class RegulationControllerIntegrationTest {

    private static final Pattern ACCESS_TOKEN_PATTERN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
    private static final Pattern ID_PATTERN = Pattern.compile("\"id\":\"([^\"]+)\"");

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private CountryRepository countryRepository;

    @Autowired
    private CityRepository cityRepository;

    @Autowired
    private UserRepository userRepository;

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
    void regulationCrudEnforcesSpecialistRoleValidationAndSoftDelete() throws Exception {
        mockMvc.perform(get("/api/v1/regulations"))
                .andExpect(status().isUnauthorized());

        String driverToken = loginAs("drv.reg@umastar.local", Role.DRIVER);
        mockMvc.perform(get("/api/v1/regulations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.FORBIDDEN.getCode()));

        String managerToken = loginAs("mgr.reg@umastar.local", Role.LOGISTICS_MANAGER);
        String customerToken = loginAs("cust.reg@umastar.local", Role.CUSTOMER);
        mockMvc.perform(get("/api/v1/regulations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/regulations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk());

        Country jp = saveCountry("ZQ", "Japan Reg Test");
        Country vn = saveCountry("ZR", "Vietnam Reg Test");
        City tokyo = saveCity(jp, "Tokyo Reg", "Asia/Tokyo");
        City hanoi = saveCity(vn, "Hanoi Reg", "Asia/Ho_Chi_Minh");

        String specToken = loginAs("spec.reg@umastar.local", Role.TRANSPORT_SPECIALIST);

        mockMvc.perform(post("/api/v1/regulations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "countryId": "%s", "requirementType": "QUARANTINE", "requiredDocTypes": [], "quarantineDays": 7 }
                                """.formatted(jp.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.REGULATION_DOCS_REQUIRED.getCode()));

        mockMvc.perform(post("/api/v1/regulations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "countryId": "%s", "cityId": "%s", "requirementType": "CUSTOMS", "requiredDocTypes": ["IMPORT_PERMIT"] }
                                """.formatted(jp.getId(), hanoi.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.CITY_NOT_IN_COUNTRY.getCode()));

        // Create nationwide regulation (cityId = null)
        String nationwideJson = mockMvc.perform(post("/api/v1/regulations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "countryId": "%s",
                                  "checkpointName": "Toàn quốc",
                                  "requirementType": "QUARANTINE",
                                  "description": "Cách ly 14 ngày",
                                  "requiredDocTypes": ["IMPORT_PERMIT", "HEALTH_CERT"],
                                  "quarantineDays": 14,
                                  "effectiveDate": "2026-12-01"
                                }
                                """.formatted(jp.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.countryIsoCode").value("ZQ"))
                .andExpect(jsonPath("$.cityId").isEmpty())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.updatedByName").value("Specialist Tester"))
                .andReturn().getResponse().getContentAsString();

        Matcher idMatcher = ID_PATTERN.matcher(nationwideJson);
        assertTrue(idMatcher.find());
        String regId = idMatcher.group(1);

        // Manager va Customer khong duoc tao quy dinh
        mockMvc.perform(post("/api/v1/regulations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "countryId": "%s", "requirementType": "QUARANTINE", "requiredDocTypes": ["IMPORT_PERMIT"] }
                                """.formatted(jp.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.FORBIDDEN.getCode()));
        mockMvc.perform(post("/api/v1/regulations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "countryId": "%s", "requirementType": "QUARANTINE", "requiredDocTypes": ["IMPORT_PERMIT"] }
                                """.formatted(jp.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.FORBIDDEN.getCode()));

        // Search returns nationwide regulation even when cityId is null
        mockMvc.perform(get("/api/v1/regulations")
                        .param("countryId", jp.getId().toString())
                        .param("keyword", "Toàn quốc")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(regId)));

        // Customer xem duoc quy dinh dang hieu luc
        mockMvc.perform(get("/api/v1/regulations/{id}", regId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        // Soft delete sets active=false
        mockMvc.perform(delete("/api/v1/regulations/{id}", regId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken))
                .andExpect(status().isNoContent());

        // Specialist va Manager van xem duoc quy dinh da vo hieu hoa; Customer khong thay
        mockMvc.perform(get("/api/v1/regulations/{id}", regId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        mockMvc.perform(get("/api/v1/regulations/{id}", regId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        mockMvc.perform(get("/api/v1/regulations/{id}", regId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.REGULATION_NOT_FOUND.getCode()));
        mockMvc.perform(get("/api/v1/regulations")
                        .param("countryId", jp.getId().toString())
                        .param("active", "false")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", not(hasItem(regId))));

        // Update binds city and reactivates
        mockMvc.perform(put("/api/v1/regulations/{id}", regId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "countryId": "%s",
                                  "cityId": "%s",
                                  "checkpointName": "Narita Quarantine",
                                  "requirementType": "HEALTH",
                                  "description": "Cập nhật kiểm tra",
                                  "requiredDocTypes": ["VACCINATION_CERT"],
                                  "quarantineDays": 7,
                                  "effectiveDate": "2026-12-15",
                                  "active": true
                                }
                                """.formatted(jp.getId(), tokyo.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.cityName").value("Tokyo Reg"))
                .andExpect(jsonPath("$.quarantineDays").value(7));
    }

    private Country saveCountry(String isoCode, String name) {
        Country c = new Country();
        c.setIsoCode(isoCode);
        c.setName(name);
        c.setPartner(true);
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

    private String loginAs(String email, Role role) throws Exception {
        User u = new User();
        u.setFullName(role == Role.TRANSPORT_SPECIALIST ? "Specialist Tester" : "Manager Tester");
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Password1"));
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        u.setEmailVerified(true);
        userRepository.saveAndFlush(u);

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

