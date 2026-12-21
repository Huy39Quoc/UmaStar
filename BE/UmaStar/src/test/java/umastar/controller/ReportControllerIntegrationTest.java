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
import umastar.entity.Handover;
import umastar.entity.Incident;
import umastar.entity.RouteChangeRequest;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.User;
import umastar.entity.Vehicle;
import umastar.enums.ChangeRequestStatus;
import umastar.enums.CustomerType;
import umastar.enums.IncidentStatus;
import umastar.enums.IncidentType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.Severity;
import umastar.enums.TransportType;
import umastar.enums.TripStatus;
import umastar.enums.UserStatus;
import umastar.enums.VehicleStatus;
import umastar.enums.VehicleType;
import umastar.exception.ErrorCode;
import umastar.repository.CityRepository;
import umastar.repository.CountryRepository;
import umastar.repository.CustomerRepository;
import umastar.repository.HandoverRepository;
import umastar.repository.IncidentRepository;
import umastar.repository.RouteChangeRequestRepository;
import umastar.repository.TransportOrderRepository;
import umastar.repository.TripRepository;
import umastar.repository.UserRepository;
import umastar.repository.VehicleRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class ReportControllerIntegrationTest {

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
    private TransportOrderRepository orderRepository;
    @Autowired
    private VehicleRepository vehicleRepository;
    @Autowired
    private TripRepository tripRepository;
    @Autowired
    private HandoverRepository handoverRepository;
    @Autowired
    private IncidentRepository incidentRepository;
    @Autowired
    private RouteChangeRequestRepository routeChangeRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private EntityManager entityManager;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void reportEndpointsAggregatePostgresDataAndEnforceManagerRoleAndValidation() throws Exception {
        saveUser("rpt-mgr@umastar.test", "Manager Report", Role.LOGISTICS_MANAGER);
        User coord = saveUser("rpt-coord@umastar.test", "Coord Report", Role.FLEET_COORDINATOR);
        User driver = saveUser("rpt-drv@umastar.test", "Driver Report", Role.DRIVER);
        Customer custUsd = saveCustomer("rpt-cust1@umastar.test", "CLB USD");
        Customer custVnd = saveCustomer("rpt-cust2@umastar.test", "CLB VND");

        Country country = saveCountry("RP", "Japan");
        City city = saveCity(country, "Sapporo");
        Vehicle v1 = saveVehicle("RPT-TRK-01");
        Vehicle v2 = saveVehicle("RPT-TRK-02");
        Vehicle v3 = saveVehicle("RPT-TRK-03");

        Instant now = Instant.now();
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        String from = today.minusDays(5).toString();
        String to = today.toString();

        // Completed USD order with actual cost overrun and approved route change extra cost
        TransportOrder completedUsd = saveOrder(custUsd, country, city, coord, "ORD-RPT-1",
                TransportType.DOMESTIC, "USD", new BigDecimal("2000.00"), new BigDecimal("2450.00"), OrderStatus.COMPLETED);
        Trip t1 = saveTrip(completedUsd, v1, TripStatus.DELIVERED,
                now.minus(2, ChronoUnit.DAYS), now.minus(2, ChronoUnit.DAYS).plus(10, ChronoUnit.MINUTES));
        saveHandover(t1, completedUsd, driver, now.minus(2, ChronoUnit.DAYS), true, now.minus(1, ChronoUnit.DAYS));

        RouteChangeRequest approvedRc = new RouteChangeRequest();
        approvedRc.setTrip(t1);
        approvedRc.setReason("Tránh bão");
        approvedRc.setNewRouteSummary("Đường vòng");
        approvedRc.setExtraCost(new BigDecimal("300.00"));
        approvedRc.setRequestedBy(coord);
        approvedRc.setStatus(ChangeRequestStatus.APPROVED);
        routeChangeRepository.saveAndFlush(approvedRc);

        // Completed VND order delivered late (50 minutes > 30m tolerance)
        TransportOrder completedVnd = saveOrder(custVnd, country, city, coord, "ORD-RPT-2",
                TransportType.INTERNATIONAL, "VND", new BigDecimal("30000000.00"), new BigDecimal("29000000.00"), OrderStatus.COMPLETED);
        Trip t2 = saveTrip(completedVnd, v2, TripStatus.DELIVERED,
                now.minus(1, ChronoUnit.DAYS), now.minus(1, ChronoUnit.DAYS).plus(50, ChronoUnit.MINUTES));
        saveHandover(t2, completedVnd, driver, now.minus(1, ChronoUnit.DAYS), true, now.minus(12, ChronoUnit.HOURS));

        // Active IN_TRANSIT trip with OPEN CRITICAL incident & PENDING route change for summary dashboard
        TransportOrder activeOrder = saveOrder(custUsd, country, city, coord, "ORD-RPT-3",
                TransportType.DOMESTIC, "USD", new BigDecimal("1200.00"), null, OrderStatus.IN_TRANSIT);
        Trip activeTrip = saveTrip(activeOrder, v3, TripStatus.IN_TRANSIT, now.plus(3, ChronoUnit.HOURS), null);

        Incident openCrit = new Incident();
        openCrit.setTrip(activeTrip);
        openCrit.setReportedBy(driver);
        openCrit.setIncidentType(IncidentType.VEHICLE_BREAKDOWN);
        openCrit.setSeverity(Severity.CRITICAL);
        openCrit.setStatus(IncidentStatus.OPEN);
        openCrit.setDescription("Xe gặp sự cố hộp số");
        openCrit.setReportedAt(now);
        incidentRepository.saveAndFlush(openCrit);

        RouteChangeRequest pendingRc = new RouteChangeRequest();
        pendingRc.setTrip(activeTrip);
        pendingRc.setIncident(openCrit);
        pendingRc.setReason("Chờ điều hướng xe thay thế");
        pendingRc.setNewRouteSummary("Đổi tuyến QL1");
        pendingRc.setExtraCost(BigDecimal.ZERO);
        pendingRc.setRequestedBy(coord);
        pendingRc.setStatus(ChangeRequestStatus.PENDING);
        routeChangeRepository.saveAndFlush(pendingRc);

        entityManager.flush();
        entityManager.clear();

        String mgrToken = login("rpt-mgr@umastar.test");
        String coordToken = login("rpt-coord@umastar.test");

        // 1. Security & validation checks
        mockMvc.perform(get("/api/v1/reports/summary"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/reports/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reports/revenue")
                        .param("from", to)
                        .param("to", from)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.REPORT_INVALID_RANGE.getCode()));
        mockMvc.perform(get("/api/v1/reports/revenue")
                        .param("from", from)
                        .param("to", to)
                        .param("groupBy", "unknown")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.REPORT_INVALID_GROUP_BY.getCode()));

        // 2. Revenue report grouped by transportType
        mockMvc.perform(get("/api/v1/reports/revenue")
                        .param("from", from)
                        .param("to", to)
                        .param("groupBy", "transportType")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.groupBy").value("TRANSPORT_TYPE"))
                .andExpect(jsonPath("$.groups.length()").value(2))
                .andExpect(jsonPath("$.totals.length()").value(2));

        // 3. Cost report: USD variance = +450.00, approved extra = 300.00, 1 overrun (ORD-RPT-1)
        mockMvc.perform(get("/api/v1/reports/costs")
                        .param("from", from)
                        .param("to", to)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summaries.length()").value(2))
                .andExpect(jsonPath("$.topOverruns.length()").value(1))
                .andExpect(jsonPath("$.topOverruns[0].orderCode").value("ORD-RPT-1"))
                .andExpect(jsonPath("$.topOverruns[0].variance").value(450.00))
                .andExpect(jsonPath("$.topOverruns[0].approvedExtraCost").value(300.00));

        // 4. On-time delivery report: 1 on-time (10m <= 30m), 1 late (50m > 30m) -> 50.0%
        mockMvc.perform(get("/api/v1/reports/on-time-delivery")
                        .param("from", from)
                        .param("to", to)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveredTrips").value(2))
                .andExpect(jsonPath("$.onTimeTrips").value(1))
                .andExpect(jsonPath("$.lateTrips").value(1))
                .andExpect(jsonPath("$.onTimeRatePercent").value(50.0))
                .andExpect(jsonPath("$.averageDelayMinutes").value(50))
                .andExpect(jsonPath("$.maxDelayMinutes").value(50));

        // 5. Summary dashboard
        mockMvc.perform(get("/api/v1/reports/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeTrips").value(1))
                .andExpect(jsonPath("$.openIncidents").value(1))
                .andExpect(jsonPath("$.highSeverityOpenIncidents").value(1))
                .andExpect(jsonPath("$.pendingRouteChanges").value(1))
                .andExpect(jsonPath("$.last30Days.completedOrders").value(2))
                .andExpect(jsonPath("$.last30Days.onTimeRatePercent").value(50.0));

        // 6. CSV Exports (attachment + UTF-8 BOM + no-store + Manager-only)
        mockMvc.perform(get("/api/v1/reports/revenue/export")
                        .param("from", from)
                        .param("to", to)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isForbidden());

        byte[] revCsv = mockMvc.perform(get("/api/v1/reports/revenue/export")
                        .param("from", from)
                        .param("to", to)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("revenue_" + from + "_" + to + ".csv")))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn().getResponse().getContentAsByteArray();
        String revCsvText = new String(revCsv, java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(revCsvText.startsWith("\uFEFF"));
        assertTrue(revCsvText.contains("USD"));

        mockMvc.perform(get("/api/v1/reports/costs/export")
                        .param("from", from)
                        .param("to", to)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("costs_" + from + "_" + to + ".csv")))
                .andExpect(content().string(containsString("ORD-RPT-1")));

        mockMvc.perform(get("/api/v1/reports/on-time-delivery/export")
                        .param("from", from)
                        .param("to", to)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("on-time-delivery_" + from + "_" + to + ".csv")))
                .andExpect(content().string(containsString("50.0")));

        mockMvc.perform(get("/api/v1/reports/summary/export")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("summary_" + today + ".csv")))
                .andExpect(content().string(containsString("30 ngày gần nhất - doanh thu USD")));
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
        city.setTimezone("Asia/Tokyo");
        city.setActive(true);
        return cityRepository.saveAndFlush(city);
    }

    private Vehicle saveVehicle(String plate) {
        Vehicle v = new Vehicle();
        v.setVehicleType(VehicleType.HORSE_TRUCK);
        v.setCodeOrPlate(plate);
        v.setCapacityHorses(4);
        v.setStatus(VehicleStatus.AVAILABLE);
        return vehicleRepository.saveAndFlush(v);
    }

    private TransportOrder saveOrder(Customer cust, Country country, City city, User coordinator,
                                     String code, TransportType type, String currency,
                                     BigDecimal quotedPrice, BigDecimal actualCost, OrderStatus status) {
        TransportOrder order = new TransportOrder();
        order.setOrderCode(code);
        order.setCustomer(cust);
        order.setOriginCountry(country);
        order.setOriginCity(city);
        order.setDestCountry(country);
        order.setDestCity(city);
        order.setTransportType(type);
        order.setRequestedDeparture(Instant.now().minus(5, ChronoUnit.DAYS));
        order.setHorseCount(1);
        order.setCurrency(currency);
        order.setQuotedPrice(quotedPrice);
        order.setActualCost(actualCost);
        order.setStatus(status);
        order.setCoordinator(coordinator);
        return orderRepository.saveAndFlush(order);
    }

    private Trip saveTrip(TransportOrder order, Vehicle vehicle, TripStatus status, Instant plannedEnd, Instant actualEnd) {
        Trip trip = new Trip();
        trip.setOrder(order);
        trip.setVehicle(vehicle);
        trip.setSequenceNo(1);
        trip.setPlannedStart(plannedEnd.minus(5, ChronoUnit.HOURS));
        trip.setPlannedEnd(plannedEnd);
        trip.setActualStart(plannedEnd.minus(5, ChronoUnit.HOURS));
        trip.setActualEnd(actualEnd);
        trip.setStatus(status);
        trip.setConfirmed(true);
        return tripRepository.saveAndFlush(trip);
    }

    private void saveHandover(Trip trip, TransportOrder order, User driver, Instant handedOverAt,
                              boolean confirmed, Instant confirmedAt) {
        Handover h = new Handover();
        h.setTrip(trip);
        h.setOrder(order);
        h.setReceiverName("Người nhận");
        h.setReceiverPhone("0901234567");
        h.setHandedOverBy(driver);
        h.setHandedOverAt(handedOverAt);
        h.setConfirmedByCustomer(confirmed);
        h.setConfirmedAt(confirmedAt);
        handoverRepository.saveAndFlush(h);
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

