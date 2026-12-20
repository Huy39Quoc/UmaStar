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
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.TripStop;
import umastar.entity.User;
import umastar.entity.Vehicle;
import umastar.enums.AssignmentRole;
import umastar.enums.CustomerType;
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
import umastar.repository.HandoverRepository;
import umastar.repository.TransportOrderRepository;
import umastar.repository.TripRepository;
import umastar.repository.UserRepository;
import umastar.repository.VehicleRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class HandoverAndFinalCostControllerIntegrationTest {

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
    private VehicleRepository vehicleRepository;
    @Autowired
    private TripRepository tripRepository;
    @Autowired
    private HandoverRepository handoverRepository;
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
    void handoverConfirmationAndFinalCostFlowCompleteMultiLegOrderCleanly() throws Exception {
        Customer owner = saveCustomer("ho-cust@umastar.test", "CLB Bàn Giao");
        saveCustomer("ho-other@umastar.test", "CLB Khác");
        saveUser("ho-mgr@umastar.test", "Manager Handover", Role.LOGISTICS_MANAGER);
        User coord = saveUser("ho-coord@umastar.test", "Coord Handover", Role.FLEET_COORDINATOR);
        User driver1 = saveUser("ho-drv1@umastar.test", "Driver 1", Role.DRIVER);
        User driver2 = saveUser("ho-drv2@umastar.test", "Driver 2", Role.DRIVER);

        Country country = saveCountry("HO", "Japan");
        City city = saveCity(country, "Kyoto");
        Vehicle v1 = saveVehicle("HO-TRK-01");
        Vehicle v2 = saveVehicle("HO-TRK-02");
        TransportOrder order = saveOrder(owner, country, city, coord, "ORD-HO-001", new BigDecimal("5000.00"));

        Trip leg1 = saveInTransitTrip(order, v1, coord, driver1, 1, StopStatus.PENDING);
        Trip leg2 = saveInTransitTrip(order, v2, coord, driver2, 2, StopStatus.ARRIVED);

        String custToken = login("ho-cust@umastar.test");
        String otherCustToken = login("ho-other@umastar.test");
        String mgrToken = login("ho-mgr@umastar.test");
        String coordToken = login("ho-coord@umastar.test");
        String driver1Token = login("ho-drv1@umastar.test");
        String driver2Token = login("ho-drv2@umastar.test");

        String sigUrl1 = sampleValidSignatureUrl();
        String sigUrl2 = sampleValidSignatureUrl();
        String photoUrl1 = sampleValidImageUrl();
        String photoUrl2 = sampleValidImageUrl();

        // 1. Handover rejected if DESTINATION not ARRIVED -> 409; invalid signature (IMAGE path instead of SIGNATURE) -> 400
        mockMvc.perform(post("/api/v1/trips/{id}/handover", leg1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driver1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "receiverName": "Anh An",
                                  "receiverPhone": "0901234567",
                                  "horseConditionOnArrival": "Khỏe mạnh",
                                  "signatureUrl": "%s",
                                  "photoUrl": "%s"
                                }
                                """.formatted(sigUrl1, photoUrl1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.HANDOVER_DESTINATION_NOT_ARRIVED.getCode()));

        mockMvc.perform(post("/api/v1/trips/{id}/handover", leg2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driver2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "receiverName": "Anh An",
                                  "receiverPhone": "0901234567",
                                  "horseConditionOnArrival": "Khỏe mạnh",
                                  "signatureUrl": "%s",
                                  "photoUrl": "%s"
                                }
                                """.formatted(photoUrl2, photoUrl2)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.HANDOVER_INVALID.getCode()));

        // 2. Final cost rejected while order still IN_TRANSIT -> 409
        mockMvc.perform(patch("/api/v1/orders/{id}/final-cost", order.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "actualCost": 5200.00 }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.ORDER_FINAL_COST_NOT_ALLOWED.getCode()));

        // 3. Handover leg 2 succeeds -> leg 2 DELIVERED, v2 AVAILABLE, order STILL IN_TRANSIT because leg 1 is IN_TRANSIT
        String ho2Json = mockMvc.perform(post("/api/v1/trips/{id}/handover", leg2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driver2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "receiverName": "Anh An",
                                  "receiverPhone": "0901234567",
                                  "horseConditionOnArrival": "Ngựa bình tĩnh, ăn tốt",
                                  "signatureUrl": "%s",
                                  "photoUrl": "%s"
                                }
                                """.formatted(sigUrl2, photoUrl2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderStatus").value("IN_TRANSIT"))
                .andReturn().getResponse().getContentAsString();
        String ho2Id = extractId(ho2Json);

        // Customer confirms handover of leg 2 early -> confirmed, but order stays IN_TRANSIT
        mockMvc.perform(post("/api/v1/handovers/{id}/confirm", ho2Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "rating": 5, "feedback": "Tốt" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmedByCustomer").value(true))
                .andExpect(jsonPath("$.orderStatus").value("IN_TRANSIT"));

        // 4. Mark leg 1 DESTINATION as ARRIVED, then handover leg 1 -> order transitions IN_TRANSIT -> DELIVERED
        TripStop leg1Dest = leg1.getStops().get(1);
        leg1Dest.setStatus(StopStatus.ARRIVED);
        leg1Dest.setActualArrival(Instant.now());
        tripRepository.saveAndFlush(leg1);

        String ho1Json = mockMvc.perform(post("/api/v1/trips/{id}/handover", leg1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driver1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "receiverName": "Chị Bình",
                                  "receiverPhone": "0912345678",
                                  "handoverLocation": "Cổng A Trường Đua Kyoto",
                                  "horseConditionOnArrival": "Khỏe mạnh",
                                  "signatureUrl": "%s",
                                  "photoUrl": "%s"
                                }
                                """.formatted(sigUrl1, photoUrl1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderStatus").value("DELIVERED"))
                .andExpect(jsonPath("$.handoverLocation").value("Cổng A Trường Đua Kyoto"))
                .andReturn().getResponse().getContentAsString();
        String ho1Id = extractId(ho1Json);

        // Duplicate handover on same trip -> 409
        mockMvc.perform(post("/api/v1/trips/{id}/handover", leg1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driver1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "receiverName": "Chị Bình",
                                  "receiverPhone": "0912345678",
                                  "horseConditionOnArrival": "Khỏe mạnh",
                                  "signatureUrl": "%s",
                                  "photoUrl": "%s"
                                }
                                """.formatted(sigUrl1, photoUrl1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.HANDOVER_ALREADY_EXISTS.getCode()));

        // 5. GET handover & confirm leg 1 handover by owner -> order transitions DELIVERED -> COMPLETED
        mockMvc.perform(get("/api/v1/trips/{id}/handover", leg1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherCustToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/trips/{id}/handover", leg1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ho1Id));

        mockMvc.perform(post("/api/v1/handovers/{id}/confirm", ho1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherCustToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/handovers/{id}/confirm", ho1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "rating": 5, "feedback": "Giao ngựa rất an toàn" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("COMPLETED"));

        // 6. Manager updates final cost -> 200 (and non-manager -> 403)
        mockMvc.perform(patch("/api/v1/orders/{id}/final-cost", order.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "actualCost": 5350.25 }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/orders/{id}/final-cost", order.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "actualCost": 5350.25 }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.quotedPrice").value(5000.00))
                .andExpect(jsonPath("$.actualCost").value(5350.25));

        entityManager.flush();
        entityManager.clear();

        assertEquals(2, handoverRepository.count());
        Vehicle released1 = vehicleRepository.findById(v1.getId()).orElseThrow();
        Vehicle released2 = vehicleRepository.findById(v2.getId()).orElseThrow();
        assertEquals(VehicleStatus.AVAILABLE, released1.getStatus());
        assertEquals(VehicleStatus.AVAILABLE, released2.getStatus());
        Trip deliveredLeg1 = tripRepository.findById(leg1.getId()).orElseThrow();
        assertEquals(TripStatus.DELIVERED, deliveredLeg1.getStatus());
        assertNotNull(deliveredLeg1.getActualEnd());
    }

    private String sampleValidImageUrl() {
        return sampleUrlFor("images");
    }

    private String sampleValidSignatureUrl() {
        return sampleUrlFor("signatures");
    }

    private String sampleUrlFor(String categoryDir) {
        String id = UUID.randomUUID().toString();
        if ("cloudinary".equalsIgnoreCase(storageProvider)) {
            String cloud = cloudinaryProperties.getCloudName().trim();
            String folder = cloudinaryProperties.getFolder() == null || cloudinaryProperties.getFolder().isBlank()
                    ? "umastar" : cloudinaryProperties.getFolder().trim();
            return "https://res.cloudinary.com/" + cloud + "/image/upload/v1/" + folder + "/" + categoryDir + "/2026/12/" + id + ".png";
        }
        return categoryDir + "/2026/12/" + id + ".png";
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
                                     String code, BigDecimal quotedPrice) {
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
        order.setQuotedPrice(quotedPrice);
        order.setCurrency("USD");
        order.setStatus(OrderStatus.IN_TRANSIT);
        order.setCoordinator(coordinator);
        return orderRepository.saveAndFlush(order);
    }

    private Trip saveInTransitTrip(TransportOrder order, Vehicle vehicle, User coord, User driver,
                                   int sequenceNo, StopStatus destStatus) {
        Instant start = Instant.now().minus(4, ChronoUnit.HOURS);
        Instant end = Instant.now().plus(1, ChronoUnit.HOURS);
        Trip trip = new Trip();
        trip.setOrder(order);
        trip.setVehicle(vehicle);
        trip.setSequenceNo(sequenceNo);
        trip.setPlannedStart(start);
        trip.setPlannedEnd(end);
        trip.setActualStart(start);
        trip.setStatus(TripStatus.IN_TRANSIT);
        trip.setConfirmed(true);
        trip.setConfirmedAt(start);
        trip.setPlannedBy(coord);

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
        dest.setLocationName("Trường Đua Kyoto");
        dest.setPlannedArrival(end);
        dest.setStatus(destStatus);
        if (destStatus == StopStatus.ARRIVED) {
            dest.setActualArrival(Instant.now());
        }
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

