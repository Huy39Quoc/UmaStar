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
import umastar.repository.HorseConditionLogRepository;
import umastar.repository.HorseRepository;
import umastar.repository.NotificationRepository;
import umastar.repository.OrderHorseRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class HorseConditionControllerIntegrationTest {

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
    private HorseRepository horseRepository;
    @Autowired
    private OrderHorseRepository orderHorseRepository;
    @Autowired
    private VehicleRepository vehicleRepository;
    @Autowired
    private TripRepository tripRepository;
    @Autowired
    private HorseConditionLogRepository conditionLogRepository;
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
    void recordAndListHorseConditionsPersistLogsPhotosAndAlertAbnormalities() throws Exception {
        Customer owner = saveCustomer("hc-cust@umastar.test", "CLB Sức Khỏe");
        Customer otherCust = saveCustomer("hc-other-cust@umastar.test", "CLB Khác");
        User manager = saveUser("hc-mgr@umastar.test", "Manager Health", Role.LOGISTICS_MANAGER);
        User specialist = saveUser("hc-spec@umastar.test", "Specialist Health", Role.TRANSPORT_SPECIALIST);
        User coord = saveUser("hc-coord@umastar.test", "Coord Health", Role.FLEET_COORDINATOR);
        User otherCoord = saveUser("hc-coord2@umastar.test", "Other Coord", Role.FLEET_COORDINATOR);
        User driver = saveUser("hc-driver@umastar.test", "Driver Health", Role.DRIVER);
        User escort = saveUser("hc-escort@umastar.test", "Escort Health", Role.ESCORT);
        User otherDriver = saveUser("hc-driver2@umastar.test", "Other Driver", Role.DRIVER);

        Country country = saveCountry("HP", "Japan");
        City city = saveCity(country, "Osaka");
        Vehicle vehicle = saveVehicle("HC-TRUCK-01");
        TransportOrder order = saveOrder(owner, country, city, coord, "ORD-HC-001", OrderStatus.READY);

        Horse horse1 = saveHorse(owner, "Oguri Cap", "MC-HC-001");
        Horse horse2 = saveHorse(owner, "Gold Ship", "MC-HC-002");
        Horse outsideHorse = saveHorse(otherCust, "Outsider", "MC-HC-999");
        saveOrderHorse(order, horse1);
        saveOrderHorse(order, horse2);

        Trip trip = savePlannedTrip(order, vehicle, coord, driver, escort);

        String driverToken = login("hc-driver@umastar.test");
        String escortToken = login("hc-escort@umastar.test");
        String otherDriverToken = login("hc-driver2@umastar.test");
        String coordToken = login("hc-coord@umastar.test");
        String otherCoordToken = login("hc-coord2@umastar.test");
        String custToken = login("hc-cust@umastar.test");
        String otherCustToken = login("hc-other-cust@umastar.test");
        String managerToken = login("hc-mgr@umastar.test");
        String specialistToken = login("hc-spec@umastar.test");

        String validPhoto1 = sampleValidImageUrl();
        String validPhoto2 = sampleValidImageUrl();

        // 1. Unauthenticated -> 401; Non-driver/escort -> 403; Unassigned driver -> 403
        mockMvc.perform(post("/api/v1/trips/{id}/horse-conditions", trip.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/trips/{id}/horse-conditions", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "horseId": "%s", "stage": "PRE_DEPARTURE", "condition": "STABLE" }
                                """.formatted(horse1.getId())))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/trips/{id}/horse-conditions", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherDriverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "horseId": "%s", "stage": "PRE_DEPARTURE", "condition": "STABLE" }
                                """.formatted(horse1.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_ASSIGNED_STAFF.getCode()));

        // 2. PLANNED trip rejects IN_TRANSIT stage -> 409
        mockMvc.perform(post("/api/v1/trips/{id}/horse-conditions", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "horseId": "%s", "stage": "IN_TRANSIT", "condition": "STABLE" }
                                """.formatted(horse1.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.HORSE_CONDITION_STAGE_INVALID.getCode()));

        // 3. Horse not in order -> 400; NOT_EATING without note -> 400; >5 photos -> 400
        mockMvc.perform(post("/api/v1/trips/{id}/horse-conditions", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "horseId": "%s", "stage": "PRE_DEPARTURE", "condition": "STABLE" }
                                """.formatted(outsideHorse.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_HORSE_NOT_IN_ORDER.getCode()));

        mockMvc.perform(post("/api/v1/trips/{id}/horse-conditions", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "horseId": "%s", "stage": "PRE_DEPARTURE", "condition": "NOT_EATING", "note": "   " }
                                """.formatted(horse1.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.HORSE_CONDITION_INVALID.getCode()));

        mockMvc.perform(post("/api/v1/trips/{id}/horse-conditions", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "horseId": "%s",
                                  "stage": "PRE_DEPARTURE",
                                  "condition": "STABLE",
                                  "photoUrls": ["%s", "%s", "%s", "%s", "%s", "%s"]
                                }
                                """.formatted(horse1.getId(), validPhoto1, validPhoto2, validPhoto1, validPhoto2,
                                validPhoto1, validPhoto2)))
                .andExpect(status().isBadRequest());

        // 4. Valid PRE_DEPARTURE log when PLANNED -> 201, no notification sent
        mockMvc.perform(post("/api/v1/trips/{id}/horse-conditions", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "horseId": "%s",
                                  "stage": "PRE_DEPARTURE",
                                  "condition": "STABLE",
                                  "note": "Ăn uống bình thường trước giờ đi",
                                  "photoUrls": ["%s", "  "]
                                }
                                """.formatted(horse1.getId(), validPhoto1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.horseId").value(horse1.getId().toString()))
                .andExpect(jsonPath("$.horseName").value("Oguri Cap"))
                .andExpect(jsonPath("$.stage").value("PRE_DEPARTURE"))
                .andExpect(jsonPath("$.condition").value("STABLE"))
                .andExpect(jsonPath("$.photoUrls.length()").value(1))
                .andExpect(jsonPath("$.recordedByName").value("Driver Health"));

        assertEquals(0, notificationRepository.countByUserIdAndReadFalse(coord.getId()));

        // 5. Start trip -> ESCORT logs abnormal IN_TRANSIT condition for horse2 -> alerts Coordinator & Manager
        mockMvc.perform(post("/api/v1/trips/{id}/start", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/trips/{id}/horse-conditions", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + escortToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "horseId": "%s",
                                  "stage": "IN_TRANSIT",
                                  "condition": "STRESSED",
                                  "note": "Ngựa bồn chồn khi qua đèo",
                                  "photoUrls": ["%s", "%s"]
                                }
                                """.formatted(horse2.getId(), validPhoto1, validPhoto2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.condition").value("STRESSED"))
                .andExpect(jsonPath("$.photoUrls.length()").value(2));

        entityManager.flush();
        entityManager.clear();

        assertEquals(2, conditionLogRepository.count());
        assertTrue(notificationRepository.findByUserId(coord.getId(), PageRequest.of(0, 10))
                .getContent().stream().anyMatch(n -> n.getType() == NotificationType.INCIDENT_ALERT));
        assertTrue(notificationRepository.findByUserId(manager.getId(), PageRequest.of(0, 10))
                .getContent().stream().anyMatch(n -> n.getType() == NotificationType.INCIDENT_ALERT));

        // 6. GET RBAC & filters
        mockMvc.perform(get("/api/v1/trips/{id}/horse-conditions", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherCustToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_FOUND.getCode()));

        mockMvc.perform(get("/api/v1/trips/{id}/horse-conditions", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherCoordToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_ASSIGNED_COORDINATOR.getCode()));

        mockMvc.perform(get("/api/v1/trips/{id}/horse-conditions", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherDriverToken))
                .andExpect(status().isForbidden());

        for (String token : new String[]{custToken, coordToken, managerToken, specialistToken, driverToken, escortToken}) {
            mockMvc.perform(get("/api/v1/trips/{id}/horse-conditions", trip.getId())
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2));
        }

        mockMvc.perform(get("/api/v1/trips/{id}/horse-conditions", trip.getId())
                        .param("horseId", horse2.getId().toString())
                        .param("stage", "IN_TRANSIT")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].horseName").value("Gold Ship"))
                .andExpect(jsonPath("$.content[0].photoUrls.length()").value(2));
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
        v.setStatus(VehicleStatus.AVAILABLE);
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
        order.setHorseCount(2);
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

    private Trip savePlannedTrip(TransportOrder order, Vehicle vehicle, User coord, User driver, User escort) {
        Instant start = Instant.now().plus(2, ChronoUnit.DAYS);
        Instant end = start.plus(8, ChronoUnit.HOURS);

        Trip trip = new Trip();
        trip.setOrder(order);
        trip.setVehicle(vehicle);
        trip.setSequenceNo(1);
        trip.setPlannedStart(start);
        trip.setPlannedEnd(end);
        trip.setStatus(TripStatus.PLANNED);
        trip.setConfirmed(true);
        trip.setConfirmedAt(Instant.now());
        trip.setPlannedBy(coord);

        TripStop origin = new TripStop();
        origin.setTrip(trip);
        origin.setSequenceNo(1);
        origin.setStopType(StopType.ORIGIN);
        origin.setLocationName("Chuồng Xuất Phát");
        origin.setPlannedArrival(start);
        TripStop dest = new TripStop();
        dest.setTrip(trip);
        dest.setSequenceNo(2);
        dest.setStopType(StopType.DESTINATION);
        dest.setLocationName("Trường Đua");
        dest.setPlannedArrival(end);
        trip.getStops().add(origin);
        trip.getStops().add(dest);

        TripAssignment a1 = new TripAssignment();
        a1.setTrip(trip);
        a1.setUser(driver);
        a1.setAssignmentRole(AssignmentRole.DRIVER);
        a1.setAssignedBy(coord);
        TripAssignment a2 = new TripAssignment();
        a2.setTrip(trip);
        a2.setUser(escort);
        a2.setAssignmentRole(AssignmentRole.ESCORT);
        a2.setAssignedBy(coord);
        trip.getAssignments().add(a1);
        trip.getAssignments().add(a2);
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
}

