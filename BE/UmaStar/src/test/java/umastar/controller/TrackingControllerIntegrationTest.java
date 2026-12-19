package umastar.controller;

import jakarta.persistence.EntityManager;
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
import umastar.entity.City;
import umastar.entity.Country;
import umastar.entity.Customer;
import umastar.entity.Horse;
import umastar.entity.HorseConditionLog;
import umastar.entity.Incident;
import umastar.entity.OrderHorse;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.TripLocationLog;
import umastar.entity.TripStatusLog;
import umastar.entity.TripStop;
import umastar.entity.User;
import umastar.entity.Vehicle;
import umastar.enums.AssignmentRole;
import umastar.enums.CustomerType;
import umastar.enums.HorseCondition;
import umastar.enums.HorseConditionStage;
import umastar.enums.IncidentStatus;
import umastar.enums.IncidentType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.Severity;
import umastar.enums.StopStatus;
import umastar.enums.StopType;
import umastar.enums.TransportType;
import umastar.enums.TripLogStatus;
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
import umastar.repository.IncidentRepository;
import umastar.repository.OrderHorseRepository;
import umastar.repository.TransportOrderRepository;
import umastar.repository.TripLocationLogRepository;
import umastar.repository.TripRepository;
import umastar.repository.TripStatusLogRepository;
import umastar.repository.UserRepository;
import umastar.repository.VehicleRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class TrackingControllerIntegrationTest {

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
    private TripStatusLogRepository statusLogRepository;
    @Autowired
    private TripLocationLogRepository locationLogRepository;
    @Autowired
    private IncidentRepository incidentRepository;
    @Autowired
    private HorseConditionLogRepository conditionLogRepository;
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
    void tripAndOrderTrackingReturnFullTimelineGpsOpenIncidentsAndLatestHorseConditions() throws Exception {
        Customer owner = saveCustomer("trk-cust@umastar.test", "CLB Tracking");
        Customer otherCust = saveCustomer("trk-other-cust@umastar.test", "CLB Khác");
        User manager = saveUser("trk-mgr@umastar.test", "Manager Tracking", Role.LOGISTICS_MANAGER);
        User specialist = saveUser("trk-spec@umastar.test", "Specialist Tracking", Role.TRANSPORT_SPECIALIST);
        User coord = saveUser("trk-coord@umastar.test", "Coord Tracking", Role.FLEET_COORDINATOR);
        User otherCoord = saveUser("trk-coord2@umastar.test", "Other Coord", Role.FLEET_COORDINATOR);
        User driver1 = saveUser("trk-driver1@umastar.test", "Driver 1", Role.DRIVER);
        User escort1 = saveUser("trk-escort1@umastar.test", "Escort 1", Role.ESCORT);
        User driver2 = saveUser("trk-driver2@umastar.test", "Driver 2", Role.DRIVER);
        User outsiderDriver = saveUser("trk-driver3@umastar.test", "Driver 3", Role.DRIVER);

        Country country = saveCountry("JP", "Japan");
        City city = saveCity(country, "Tokyo");
        Vehicle v1 = saveVehicle("TRK-51A-01");
        Vehicle v2 = saveVehicle("TRK-51A-02");
        TransportOrder order = saveOrder(owner, country, city, coord, "ORD-TRK-001", OrderStatus.IN_TRANSIT);

        Horse h1 = saveHorse(owner, "Kitasan Black", "MC-TRK-01");
        Horse h2 = saveHorse(owner, "Special Week", "MC-TRK-02");
        saveOrderHorse(order, h1);
        saveOrderHorse(order, h2);

        Instant now = Instant.now();
        Trip leg1 = saveTrip(order, v1, coord, driver1, escort1, 1, TripStatus.IN_TRANSIT,
                now.minus(3, ChronoUnit.HOURS), now.plus(3, ChronoUnit.HOURS), 35.6895, 139.6917, now.minus(1, ChronoUnit.MINUTES));
        Trip leg2 = saveTrip(order, v2, coord, driver2, null, 2, TripStatus.PLANNED,
                now.plus(4, ChronoUnit.HOURS), now.plus(8, ChronoUnit.HOURS), null, null, null);

        // Status logs on leg 1
        TripStatusLog statusLog = new TripStatusLog();
        statusLog.setTrip(leg1);
        statusLog.setStop(leg1.getStops().get(0));
        statusLog.setStatus(TripLogStatus.DEPARTED);
        statusLog.setNote("Xuất phát đúng giờ");
        statusLog.setReportedBy(driver1);
        statusLog.setReportedAt(now.minus(2, ChronoUnit.HOURS));
        statusLogRepository.saveAndFlush(statusLog);

        // Location path on leg 1 (3 points chronological)
        Instant t1 = now.minus(30, ChronoUnit.MINUTES);
        Instant t2 = now.minus(15, ChronoUnit.MINUTES);
        Instant t3 = now.minus(1, ChronoUnit.MINUTES);
        saveLocationLog(leg1, driver1, 35.6700, 139.6500, 50.0, 45.0, t1);
        saveLocationLog(leg1, driver1, 35.6800, 139.6700, 62.5, 50.0, t2);
        saveLocationLog(leg1, driver1, 35.6895, 139.6917, 58.0, 55.0, t3);

        // Incidents on leg 1: OPEN + HANDLING should appear; RESOLVED should be filtered out
        saveIncident(leg1, driver1, IncidentType.TRAFFIC_JAM, Severity.MEDIUM, IncidentStatus.OPEN, "Kẹt xe cao tốc", now.minus(10, ChronoUnit.MINUTES), null);
        saveIncident(leg1, driver1, IncidentType.HORSE_MEDICAL, Severity.HIGH, IncidentStatus.HANDLING, "Ngựa hơi mệt", now.minus(5, ChronoUnit.MINUTES), h1);
        saveIncident(leg1, driver1, IncidentType.BAD_WEATHER, Severity.LOW, IncidentStatus.RESOLVED, "Mưa đã tạnh", now.minus(20, ChronoUnit.MINUTES), null);

        // Horse condition logs on leg 1: h1 has 2 logs with IDENTICAL recordedAt -> findLatestPerHorse must return ONLY 1 per horse!
        Instant condTime = now.minus(8, ChronoUnit.MINUTES);
        String photoUrl = sampleValidImageUrl();
        saveCondition(leg1, h1, driver1, HorseConditionStage.PRE_DEPARTURE, HorseCondition.STABLE, "Khỏe", List.of(), now.minus(2, ChronoUnit.HOURS));
        saveCondition(leg1, h1, escort1, HorseConditionStage.IN_TRANSIT, HorseCondition.STRESSED, "Hơi căng thẳng", List.of(photoUrl), condTime);
        saveCondition(leg1, h1, escort1, HorseConditionStage.IN_TRANSIT, HorseCondition.CLIMATE_CHANGE, "Thay đổi nhiệt độ", List.of(photoUrl), condTime);
        saveCondition(leg1, h2, driver1, HorseConditionStage.PRE_DEPARTURE, HorseCondition.STABLE, "Ổn định", List.of(), now.minus(1, ChronoUnit.HOURS));

        entityManager.flush();
        entityManager.clear();

        String custToken = login("trk-cust@umastar.test");
        String otherCustToken = login("trk-other-cust@umastar.test");
        String mgrToken = login("trk-mgr@umastar.test");
        String specToken = login("trk-spec@umastar.test");
        String coordToken = login("trk-coord@umastar.test");
        String otherCoordToken = login("trk-coord2@umastar.test");
        String driver1Token = login("trk-driver1@umastar.test");
        String escort1Token = login("trk-escort1@umastar.test");
        String driver2Token = login("trk-driver2@umastar.test");
        String outsiderDriverToken = login("trk-driver3@umastar.test");

        // 1. Auth & RBAC on trip tracking
        mockMvc.perform(get("/api/v1/trips/{id}/tracking", leg1.getId()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/trips/{id}/tracking", leg1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherCustToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_FOUND.getCode()));
        mockMvc.perform(get("/api/v1/trips/{id}/tracking", leg1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherCoordToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_ASSIGNED_COORDINATOR.getCode()));
        mockMvc.perform(get("/api/v1/trips/{id}/tracking", leg1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driver2Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_ASSIGNED_STAFF.getCode()));
        mockMvc.perform(get("/api/v1/trips/{id}/tracking", leg1.getId())
                        .param("since", "not-a-timestamp")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_REQUEST.getCode()));

        // 2. Allowed viewers see full trip tracking payload (stops, statusLogs, path ASC, openIncidents without RESOLVED, 1 latest condition per horse)
        for (String token : new String[]{custToken, mgrToken, specToken, coordToken, driver1Token, escort1Token}) {
            mockMvc.perform(get("/api/v1/trips/{id}/tracking", leg1.getId())
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tripId").value(leg1.getId().toString()))
                    .andExpect(jsonPath("$.currentLat").value(35.6895))
                    .andExpect(jsonPath("$.currentLng").value(139.6917))
                    .andExpect(jsonPath("$.stops.length()").value(2))
                    .andExpect(jsonPath("$.statusLogs.length()").value(1))
                    .andExpect(jsonPath("$.pathTruncated").value(false))
                    .andExpect(jsonPath("$.path.length()").value(3))
                    .andExpect(jsonPath("$.path[0].latitude").value(35.6700))
                    .andExpect(jsonPath("$.path[2].latitude").value(35.6895))
                    .andExpect(jsonPath("$.openIncidents.length()").value(2))
                    .andExpect(jsonPath("$.latestHorseConditions.length()").value(2));
        }

        // 3. `since` delta query returns only points >= t2
        mockMvc.perform(get("/api/v1/trips/{id}/tracking", leg1.getId())
                        .param("since", t2.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.path.length()").value(2))
                .andExpect(jsonPath("$.path[0].latitude").value(35.6800))
                .andExpect(jsonPath("$.path[1].latitude").value(35.6895));

        // 4. Order tracking RBAC + leg filtering
        mockMvc.perform(get("/api/v1/orders/{id}/tracking", order.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherCustToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.ORDER_NOT_FOUND.getCode()));
        mockMvc.perform(get("/api/v1/orders/{id}/tracking", order.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + outsiderDriverToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_ASSIGNED_STAFF.getCode()));

        // Driver 2 only sees leg 2; Owner / Manager see both legs in order
        mockMvc.perform(get("/api/v1/orders/{id}/tracking", order.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driver2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trips.length()").value(1))
                .andExpect(jsonPath("$.trips[0].sequenceNo").value(2));

        for (String token : new String[]{custToken, mgrToken, specToken, coordToken}) {
            mockMvc.perform(get("/api/v1/orders/{id}/tracking", order.getId())
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderId").value(order.getId().toString()))
                    .andExpect(jsonPath("$.orderCode").value("ORD-TRK-001"))
                    .andExpect(jsonPath("$.trips.length()").value(2))
                    .andExpect(jsonPath("$.trips[0].sequenceNo").value(1))
                    .andExpect(jsonPath("$.trips[1].sequenceNo").value(2));
        }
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

    private Trip saveTrip(TransportOrder order, Vehicle vehicle, User coord, User driver, User escort,
                          int sequenceNo, TripStatus status, Instant start, Instant end,
                          Double lat, Double lng, Instant lastLocationAt) {
        Trip trip = new Trip();
        trip.setOrder(order);
        trip.setVehicle(vehicle);
        trip.setSequenceNo(sequenceNo);
        trip.setPlannedStart(start);
        trip.setPlannedEnd(end);
        trip.setActualStart(status == TripStatus.PLANNED ? null : start);
        trip.setStatus(status);
        trip.setConfirmed(true);
        trip.setConfirmedAt(Instant.now());
        trip.setPlannedBy(coord);
        trip.setCurrentLat(lat);
        trip.setCurrentLng(lng);
        trip.setLastLocationAt(lastLocationAt);

        TripStop origin = new TripStop();
        origin.setTrip(trip);
        origin.setSequenceNo(1);
        origin.setStopType(StopType.ORIGIN);
        origin.setLocationName("Chuồng Xuất Phát");
        origin.setPlannedArrival(start);
        origin.setStatus(status == TripStatus.PLANNED ? StopStatus.PENDING : StopStatus.ARRIVED);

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
        trip.getAssignments().add(a1);

        if (escort != null) {
            TripAssignment a2 = new TripAssignment();
            a2.setTrip(trip);
            a2.setUser(escort);
            a2.setAssignmentRole(AssignmentRole.ESCORT);
            a2.setAssignedBy(coord);
            trip.getAssignments().add(a2);
        }
        return tripRepository.saveAndFlush(trip);
    }

    private void saveLocationLog(Trip trip, User reporter, double lat, double lng, Double speedKmh, Double heading, Instant recordedAt) {
        TripLocationLog log = new TripLocationLog();
        log.setTrip(trip);
        log.setReportedBy(reporter);
        log.setLatitude(lat);
        log.setLongitude(lng);
        log.setSpeedKmh(speedKmh);
        log.setHeading(heading);
        log.setRecordedAt(recordedAt);
        locationLogRepository.saveAndFlush(log);
    }

    private void saveIncident(Trip trip, User reporter, IncidentType type, Severity severity,
                              IncidentStatus status, String description, Instant reportedAt, Horse horse) {
        Incident inc = new Incident();
        inc.setTrip(trip);
        inc.setHorse(horse);
        inc.setReportedBy(reporter);
        inc.setIncidentType(type);
        inc.setSeverity(severity);
        inc.setStatus(status);
        inc.setDescription(description);
        inc.setReportedAt(reportedAt);
        incidentRepository.saveAndFlush(inc);
    }

    private void saveCondition(Trip trip, Horse horse, User recorder, HorseConditionStage stage,
                               HorseCondition condition, String note, List<String> photos, Instant recordedAt) {
        HorseConditionLog log = new HorseConditionLog();
        log.setTrip(trip);
        log.setHorse(horse);
        log.setRecordedBy(recorder);
        log.setStage(stage);
        log.setCondition(condition);
        log.setNote(note);
        log.setPhotoUrls(photos);
        log.setRecordedAt(recordedAt);
        conditionLogRepository.saveAndFlush(log);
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

    private static void assertTrue(boolean condition) {
        org.junit.jupiter.api.Assertions.assertTrue(condition);
    }
}
