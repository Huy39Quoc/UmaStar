package umastar.controller;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import umastar.config.CloudinaryProperties;
import umastar.entity.City;
import umastar.entity.Country;
import umastar.entity.Customer;
import umastar.entity.Horse;
import umastar.entity.OrderHorse;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.TripStop;
import umastar.entity.User;
import umastar.entity.Vehicle;
import umastar.enums.AssignmentRole;
import umastar.enums.CustomerType;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.StopStatus;
import umastar.enums.StopType;
import umastar.enums.TransportType;
import umastar.enums.TripStatus;
import umastar.enums.UserStatus;
import umastar.enums.VehicleStatus;
import umastar.enums.VehicleType;
import umastar.exception.ErrorCode;
import umastar.repository.CityRepository;
import umastar.repository.CountryRepository;
import umastar.repository.CustomerRepository;
import umastar.repository.HorseRepository;
import umastar.repository.NotificationRepository;
import umastar.repository.OrderHorseRepository;
import umastar.repository.RouteChangeRequestRepository;
import umastar.repository.TransportOrderRepository;
import umastar.repository.TripRepository;
import umastar.repository.UserRepository;
import umastar.repository.VehicleRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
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
class IncidentAndRouteChangeControllerIntegrationTest {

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
    private TransportOrderRepository orderRepository;
    @Autowired
    private HorseRepository horseRepository;
    @Autowired
    private OrderHorseRepository orderHorseRepository;
    @Autowired
    private VehicleRepository vehicleRepository;
    @Autowired
    private TripRepository tripRepository;
    @Autowired
    private RouteChangeRequestRepository routeChangeRepository;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private CloudinaryProperties cloudinaryProperties;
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
    void incidentLifecycleAndRouteChangeWorkflowPersistStateEtaAndNotifications() throws Exception {
        Customer owner = saveCustomer("inc-cust@umastar.test", "CLB Sự Cố");
        saveUser("inc-mgr@umastar.test", "Manager Incident", Role.LOGISTICS_MANAGER);
        User coord = saveUser("inc-coord@umastar.test", "Coord Incident", Role.FLEET_COORDINATOR);
        saveUser("inc-coord2@umastar.test", "Other Coord", Role.FLEET_COORDINATOR);
        User driver = saveUser("inc-driver@umastar.test", "Driver Incident", Role.DRIVER);
        saveUser("inc-driver2@umastar.test", "Other Driver", Role.DRIVER);

        Country country = saveCountry("IN", "Japan");
        City city = saveCity(country, "Nagoya");
        Vehicle vehicle = saveVehicle("INC-TRUCK-01");
        TransportOrder order = saveOrder(owner, country, city, coord, "ORD-INC-001", OrderStatus.IN_TRANSIT);

        Horse horse = saveHorse(owner, "Mejiro McQueen", "MC-INC-01");
        saveOrderHorse(order, horse);

        Instant plannedEnd = Instant.now().plus(6, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
        Trip trip = saveActiveTrip(order, vehicle, coord, driver, plannedEnd);

        String driverToken = login("inc-driver@umastar.test");
        String otherDriverToken = login("inc-driver2@umastar.test");
        String coordToken = login("inc-coord@umastar.test");
        String otherCoordToken = login("inc-coord2@umastar.test");
        String mgrToken = login("inc-mgr@umastar.test");
        String custToken = login("inc-cust@umastar.test");

        String photoUrl = sampleValidImageUrl();

        // 1. Report incident: Customer -> 403; Unassigned driver -> 403; ROUTE_DEVIATION -> 400
        mockMvc.perform(post("/api/v1/trips/{id}/incidents", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "incidentType": "TRAFFIC_JAM", "severity": "LOW", "description": "Kẹt xe nhẹ ở ngã tư" }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/trips/{id}/incidents", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherDriverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "incidentType": "TRAFFIC_JAM", "severity": "LOW", "description": "Kẹt xe nhẹ ở ngã tư" }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/trips/{id}/incidents", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "incidentType": "ROUTE_DEVIATION", "severity": "HIGH", "description": "Thử tự báo lệch tuyến" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INCIDENT_INVALID.getCode()));

        // 2. Driver reports HIGH HORSE_MEDICAL incident without coords -> falls back to Trip currentLat/Lng & notifies Coord, Manager, Customer
        String incJson = mockMvc.perform(post("/api/v1/trips/{id}/incidents", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "incidentType": "HORSE_MEDICAL",
                                  "severity": "HIGH",
                                  "description": "Ngựa có dấu hiệu sốt nhẹ khi qua đèo",
                                  "horseId": "%s",
                                  "photoUrl": "%s"
                                }
                                """.formatted(horse.getId(), photoUrl)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.latitude").value(35.1815))
                .andExpect(jsonPath("$.longitude").value(136.9066))
                .andExpect(jsonPath("$.horseName").value("Mejiro McQueen"))
                .andReturn().getResponse().getContentAsString();
        String incidentId = extractId(incJson);

        assertTrue(notificationRepository.findByUserId(owner.getUser().getId(), PageRequest.of(0, 10))
                .getContent().stream().anyMatch(n -> n.getType() == NotificationType.INCIDENT_ALERT));

        // 3. List & get incidents scoped by role; Coordinator moves OPEN -> HANDLING
        mockMvc.perform(get("/api/v1/incidents")
                        .param("tripId", trip.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherCoordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));

        mockMvc.perform(get("/api/v1/incidents/{id}", incidentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(incidentId));

        mockMvc.perform(patch("/api/v1/incidents/{id}/status", incidentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "RESOLVED", "resolutionNote": "Bỏ qua HANDLING" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.INCIDENT_INVALID_STATUS_TRANSITION.getCode()));

        mockMvc.perform(patch("/api/v1/incidents/{id}/status", incidentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "HANDLING" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HANDLING"));

        // 4. Coordinator proposes route change -> second PENDING proposal blocked (409)
        Instant firstEta = plannedEnd.plus(2, ChronoUnit.HOURS);
        String rc1Json = mockMvc.perform(post("/api/v1/incidents/{id}/route-change", incidentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "reason": "Cần ghé trạm thú y gần nhất",
                                  "newRouteSummary": "Cao tốc Tomei -> Trạm thú y Hamamatsu -> Trường đua",
                                  "extraCost": 120.50,
                                  "newEta": "%s"
                                }
                                """.formatted(firstEta)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.extraCost").value(120.50))
                .andReturn().getResponse().getContentAsString();
        String rc1Id = extractId(rc1Json);

        mockMvc.perform(post("/api/v1/incidents/{id}/route-change", incidentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "reason": "Đề xuất trùng",
                                  "newRouteSummary": "Tuyến khác",
                                  "extraCost": 0,
                                  "newEta": "%s"
                                }
                                """.formatted(firstEta.plus(1, ChronoUnit.HOURS))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.ROUTE_CHANGE_ALREADY_PENDING.getCode()));

        // 5. Manager rejects first proposal without note -> 400; rejects with note -> 200
        mockMvc.perform(post("/api/v1/route-changes/{id}/reject", rc1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "decisionNote": "  " }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.ROUTE_CHANGE_DECISION_NOTE_REQUIRED.getCode()));

        mockMvc.perform(post("/api/v1/route-changes/{id}/reject", rc1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "decisionNote": "Trạm đó đang bảo trì, chọn trạm Shizuoka" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        // 6. Coordinator proposes second route change; Manager approves -> updates Trip.plannedEnd & DESTINATION stop plannedArrival
        Instant approvedEta = plannedEnd.plus(3, ChronoUnit.HOURS);
        String rc2Json = mockMvc.perform(post("/api/v1/incidents/{id}/route-change", incidentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "reason": "Chuyển sang trạm thú y Shizuoka",
                                  "newRouteSummary": "Cao tốc Tomei -> Trạm thú y Shizuoka -> Trường đua",
                                  "extraCost": 200.00,
                                  "newEta": "%s"
                                }
                                """.formatted(approvedEta)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String rc2Id = extractId(rc2Json);

        mockMvc.perform(get("/api/v1/route-changes")
                        .param("status", "PENDING")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(post("/api/v1/route-changes/{id}/approve", rc2Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "decisionNote": "Duyệt phương án Shizuoka" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // 7. Close incident -> RESOLVED with resolutionNote
        mockMvc.perform(patch("/api/v1/incidents/{id}/status", incidentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "RESOLVED", "resolutionNote": "Ngựa đã ổn định và tiếp tục lộ trình mới" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolvedByName").value("Manager Incident"));

        entityManager.flush();
        entityManager.clear();

        Trip updatedTrip = tripRepository.findWithDetailsById(trip.getId()).orElseThrow();
        assertEquals(approvedEta, updatedTrip.getPlannedEnd());
        TripStop updatedDest = updatedTrip.getStops().stream()
                .filter(s -> s.getStopType() == StopType.DESTINATION)
                .findFirst().orElseThrow();
        assertEquals(approvedEta, updatedDest.getPlannedArrival());
        assertEquals(2, routeChangeRepository.count());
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
        v.setStatus(VehicleStatus.IN_USE);
        return vehicleRepository.saveAndFlush(v);
    }

    private TransportOrder saveOrder(Customer cust, Country country, City city, User coordinator,
                                     String code, OrderStatus status) {
        TransportOrder order = new TransportOrder();
        order.setOrderCode(code);
        order.setCustomer(cust);
        order.setOriginCountry(country);
        order.setOriginCity(city);
        order.setDestCountry(country);
        order.setDestCity(city);
        order.setTransportType(TransportType.DOMESTIC);
        order.setRequestedDeparture(Instant.now().plus(5, ChronoUnit.DAYS));
        order.setHorseCount(1);
        order.setStatus(status);
        order.setCoordinator(coordinator);
        return orderRepository.saveAndFlush(order);
    }

    private Horse saveHorse(Customer owner, String name, String microchip) {
        Horse h = new Horse();
        h.setCustomer(owner);
        h.setName(name);
        h.setMicrochipNo(microchip);
        return horseRepository.saveAndFlush(h);
    }

    private void saveOrderHorse(TransportOrder order, Horse horse) {
        OrderHorse oh = new OrderHorse();
        oh.setOrder(order);
        oh.setHorse(horse);
        orderHorseRepository.saveAndFlush(oh);
    }

    private Trip saveActiveTrip(TransportOrder order, Vehicle vehicle, User coord, User driver, Instant plannedEnd) {
        Instant start = Instant.now().minus(1, ChronoUnit.HOURS);
        Trip trip = new Trip();
        trip.setOrder(order);
        trip.setVehicle(vehicle);
        trip.setSequenceNo(1);
        trip.setPlannedStart(start);
        trip.setPlannedEnd(plannedEnd);
        trip.setActualStart(start);
        trip.setStatus(TripStatus.IN_TRANSIT);
        trip.setConfirmed(true);
        trip.setConfirmedAt(start);
        trip.setPlannedBy(coord);
        trip.setCurrentLat(35.1815);
        trip.setCurrentLng(136.9066);
        trip.setLastLocationAt(Instant.now());

        TripStop origin = new TripStop();
        origin.setTrip(trip);
        origin.setSequenceNo(1);
        origin.setStopType(StopType.ORIGIN);
        origin.setLocationName("Chuồng Xuất Phát");
        origin.setPlannedArrival(start);
        origin.setStatus(StopStatus.ARRIVED);

        TripStop dest = new TripStop();
        dest.setTrip(trip);
        dest.setSequenceNo(2);
        dest.setStopType(StopType.DESTINATION);
        dest.setLocationName("Trường Đua Đích");
        dest.setPlannedArrival(plannedEnd);
        trip.getStops().add(origin);
        trip.getStops().add(dest);

        TripAssignment a = new TripAssignment();
        a.setTrip(trip);
        a.setUser(driver);
        a.setAssignmentRole(AssignmentRole.DRIVER);
        a.setAssignedBy(coord);
        trip.getAssignments().add(a);
        return tripRepository.saveAndFlush(trip);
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

    private static String extractId(String json) {
        Matcher matcher = ID_PATTERN.matcher(json);
        assertTrue(matcher.find());
        return matcher.group(1);
    }
}

