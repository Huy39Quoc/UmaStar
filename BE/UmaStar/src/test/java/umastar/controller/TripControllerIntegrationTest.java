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
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.User;
import umastar.entity.Vehicle;
import umastar.enums.AssignmentRole;
import umastar.enums.CustomerType;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class TripControllerIntegrationTest {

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
    void createUpdateCancelTripAndOrderCancelCleanupEnforceAllRules() throws Exception {
        mockMvc.perform(post("/api/v1/orders/{orderId}/trips", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        Customer cust = saveCustomer("trip.cust@umastar.local", "CLB Chuyến");
        User coord1 = saveUser("trip.coord1@umastar.local", "Điều Phối 1", Role.FLEET_COORDINATOR);
        User coord2 = saveUser("trip.coord2@umastar.local", "Điều Phối 2", Role.FLEET_COORDINATOR);
        User driver = saveUser("trip.drv@umastar.local", "Tài Xế A", Role.DRIVER);
        User mgr = saveUser("trip.mgr@umastar.local", "Quản Lý", Role.LOGISTICS_MANAGER);

        String custToken = login(cust.getUser().getEmail());
        String coord1Token = login(coord1.getEmail());
        String coord2Token = login(coord2.getEmail());
        String driverToken = login(driver.getEmail());
        String mgrToken = login(mgr.getEmail());

        Country vn = saveCountry("TV", "VN Trip Test");
        City hcm = saveCity(vn, "HCMC Trip");
        TransportOrder order1 = saveOrder(cust, vn, hcm, coord1, "ORD-TRIP-INT-1", OrderStatus.READY, 3);
        TransportOrder order2 = saveOrder(cust, vn, hcm, coord1, "ORD-TRIP-INT-2", OrderStatus.DOC_PROCESSING, 2);

        Vehicle smallTruck = saveVehicle("TR-SMALL", 2);
        Vehicle bigTruck = saveVehicle("TR-BIG", 4);
        Vehicle airStall = saveVehicle("AIR-01", 6);

        Instant start = Instant.now().plus(2, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        Instant end = start.plus(1, ChronoUnit.DAYS);

        // Manager / other Coordinator cannot create trip
        mockMvc.perform(post("/api/v1/orders/{orderId}/trips", order1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tripPayload(bigTruck.getId(), null, start, end)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/orders/{orderId}/trips", order1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tripPayload(bigTruck.getId(), null, start, end)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_ASSIGNED_COORDINATOR.getCode()));

        // Insufficient capacity rejected
        mockMvc.perform(post("/api/v1/orders/{orderId}/trips", order1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tripPayload(smallTruck.getId(), null, start, end)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_VEHICLE_CAPACITY_EXCEEDED.getCode()));

        // Create trip 1 on order1 -> sequenceNo=1
        String trip1Json = mockMvc.perform(post("/api/v1/orders/{orderId}/trips", order1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tripPayload(bigTruck.getId(), null, start, end)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sequenceNo").value(1))
                .andExpect(jsonPath("$.status").value("PLANNED"))
                .andExpect(jsonPath("$.confirmed").value(false))
                .andExpect(jsonPath("$.vehicle.id").value(bigTruck.getId().toString()))
                .andReturn().getResponse().getContentAsString();
        UUID trip1Id = extractId(trip1Json);

        // Overlapping schedule for bigTruck on order2 -> 409 TRIP_VEHICLE_SCHEDULE_CONFLICT
        mockMvc.perform(post("/api/v1/orders/{orderId}/trips", order2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tripPayload(bigTruck.getId(), null, start.plusSeconds(3600), end.plusSeconds(3600))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_VEHICLE_SCHEDULE_CONFLICT.getCode()));

        // Assign Driver and confirm trip1 via repository to verify update resets confirmation & cancel notifies Driver
        Trip trip1 = tripRepository.findById(trip1Id).orElseThrow();
        trip1.setConfirmed(true);
        trip1.setConfirmedAt(Instant.now());
        tripRepository.saveAndFlush(trip1);

        TripAssignment ta = new TripAssignment();
        ta.setTrip(trip1);
        ta.setUser(driver);
        ta.setAssignmentRole(AssignmentRole.DRIVER);
        ta.setAssignedBy(coord1);
        entityManager.persist(ta);
        entityManager.flush();
        entityManager.clear();

        // Update trip1 switches to airStall with flightNumber and clears confirmed=true -> false
        mockMvc.perform(put("/api/v1/trips/{id}", trip1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tripPayload(airStall.getId(), "VN-900", start.plus(1, ChronoUnit.DAYS), end.plus(1, ChronoUnit.DAYS))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmed").value(false))
                .andExpect(jsonPath("$.confirmedAt").isEmpty())
                .andExpect(jsonPath("$.flightNumber").value("VN-900"))
                .andExpect(jsonPath("$.vehicle.id").value(airStall.getId().toString()));

        // bigTruck is now free for order2, and cancelling trip1 frees airStall + notifies Driver
        String trip2Json = mockMvc.perform(post("/api/v1/orders/{orderId}/trips", order2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tripPayload(bigTruck.getId(), null, start, end)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sequenceNo").value(1))
                .andReturn().getResponse().getContentAsString();
        UUID trip2Id = extractId(trip2Json);

        mockMvc.perform(post("/api/v1/trips/{id}/cancel", trip1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "reason": "Đổi chặng bay" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));

        // Cancelling parent order2 cancels its PLANNED trip2 automatically and frees bigTruck
        mockMvc.perform(post("/api/v1/orders/{id}/cancel", order2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "reason": "Hủy đơn gốc" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertEquals(TripStatus.CANCELLED, tripRepository.findById(trip2Id).orElseThrow().getStatus());

        mockMvc.perform(post("/api/v1/orders/{orderId}/trips", order1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tripPayload(bigTruck.getId(), null, start, end)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sequenceNo").value(2));
    }

    @Test
    void confirmTripEnforcesCompletenessInternationalCustomsNotificationsAndReconfirm() throws Exception {
        mockMvc.perform(post("/api/v1/trips/{id}/confirm", UUID.randomUUID()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        User coord1 = saveUser("cfm-coord1@umastar.test", "Coord Confirm 1", Role.FLEET_COORDINATOR);
        User coord2 = saveUser("cfm-coord2@umastar.test", "Coord Confirm 2", Role.FLEET_COORDINATOR);
        User driver = saveUser("cfm-driver@umastar.test", "Tài Xế Confirm", Role.DRIVER);
        User escort = saveUser("cfm-escort@umastar.test", "Escort Confirm", Role.ESCORT);
        Customer customer = saveCustomer("cfm-cust@umastar.test", "CLB Confirm");
        Country jp = saveCountry("ZC", "ConfirmLand");
        City tokyo = saveCity(jp, "Tokyo");
        Vehicle truck = saveVehicle("51C-88888", 4);

        TransportOrder intlOrder = saveOrder(customer, jp, tokyo, coord1, "ORD-CFM-01", OrderStatus.READY, 2);
        intlOrder.setTransportType(TransportType.INTERNATIONAL);
        orderRepository.saveAndFlush(intlOrder);

        Instant start = Instant.now().plus(2, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        Instant end = start.plus(12, ChronoUnit.HOURS);

        String tripJson = mockMvc.perform(post("/api/v1/orders/{orderId}/trips", intlOrder.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token(coord1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tripPayload(truck.getId(), null, start, end)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID tripId = extractId(tripJson);

        String coord1Token = login(coord1.getEmail());
        String coord2Token = login(coord2.getEmail());
        String driverToken = login(driver.getEmail());

        // Wrong role / unassigned coordinator -> 403
        mockMvc.perform(post("/api/v1/trips/{id}/confirm", tripId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/trips/{id}/confirm", tripId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord2Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_ASSIGNED_COORDINATOR.getCode()));

        // Missing stops & assignments -> 409 TRIP_NOT_CONFIRMABLE
        mockMvc.perform(post("/api/v1/trips/{id}/confirm", tripId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_CONFIRMABLE.getCode()));

        // Add ORIGIN + DESTINATION + DRIVER + ESCORT (still missing CUSTOMS for INTERNATIONAL) -> 409 TRIP_NOT_CONFIRMABLE
        addStop(coord1Token, tripId, StopType.ORIGIN, "Chuồng A", start);
        addStop(coord1Token, tripId, StopType.DESTINATION, "Trường đua B", end);
        addAssignment(coord1Token, tripId, driver.getId(), AssignmentRole.DRIVER);
        addAssignment(coord1Token, tripId, escort.getId(), AssignmentRole.ESCORT);

        mockMvc.perform(post("/api/v1/trips/{id}/confirm", tripId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_CONFIRMABLE.getCode()));

        // Add CUSTOMS -> confirm succeeds -> 200 OK, confirmed=true, assignees notified
        addStop(coord1Token, tripId, StopType.CUSTOMS, "Cửa khẩu Narita", start.plus(6, ChronoUnit.HOURS));

        mockMvc.perform(post("/api/v1/trips/{id}/confirm", tripId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmed").value(true))
                .andExpect(jsonPath("$.confirmedAt").isNotEmpty());

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));

        // Duplicate confirm -> 409 TRIP_ALREADY_CONFIRMED
        mockMvc.perform(post("/api/v1/trips/{id}/confirm", tripId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_ALREADY_CONFIRMED.getCode()));
    }

    private String coord1Token(User coord) throws Exception {
        return login(coord.getEmail());
    }

    private void addStop(String token, UUID tripId, StopType type, String location, Instant arrival) throws Exception {
        mockMvc.perform(post("/api/v1/trips/{id}/stops", tripId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "stopType": "%s",
                                  "locationName": "%s",
                                  "plannedArrival": "%s"
                                }
                                """.formatted(type.name(), location, arrival)))
                .andExpect(status().isCreated());
    }

    private void addAssignment(String token, UUID tripId, UUID userId, AssignmentRole role) throws Exception {
        mockMvc.perform(post("/api/v1/trips/{id}/assignments", tripId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "%s",
                                  "assignmentRole": "%s"
                                }
                                """.formatted(userId, role.name())))
                .andExpect(status().isCreated());
    }

    private static String tripPayload(UUID vehicleId, String flightNumber, Instant start, Instant end) {
        String flightJson = flightNumber == null ? "null" : "\"" + flightNumber + "\"";
        return """
                {
                  "vehicleId": "%s",
                  "flightNumber": %s,
                  "plannedStart": "%s",
                  "plannedEnd": "%s"
                }
                """.formatted(vehicleId, flightJson, start, end);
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

    private Vehicle saveVehicle(String plate, int capacity) {
        Vehicle v = new Vehicle();
        v.setVehicleType(VehicleType.HORSE_TRUCK);
        v.setCodeOrPlate(plate);
        v.setCapacityHorses(capacity);
        v.setStatus(VehicleStatus.AVAILABLE);
        return vehicleRepository.saveAndFlush(v);
    }

    private TransportOrder saveOrder(Customer cust, Country country, City city, User coordinator,
                                     String code, OrderStatus status, int horseCount) {
        TransportOrder order = new TransportOrder();
        order.setOrderCode(code);
        order.setCustomer(cust);
        order.setOriginCountry(country);
        order.setOriginCity(city);
        order.setDestCountry(country);
        order.setDestCity(city);
        order.setTransportType(TransportType.DOMESTIC);
        order.setRequestedDeparture(Instant.now().plus(5, ChronoUnit.DAYS));
        order.setHorseCount(horseCount);
        order.setStatus(status);
        order.setCoordinator(coordinator);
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

    private static UUID extractId(String json) {
        Matcher matcher = ID_PATTERN.matcher(json);
        assertTrue(matcher.find());
        return UUID.fromString(matcher.group(1));
    }
}

