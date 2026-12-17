package umastar.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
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
import umastar.entity.City;
import umastar.entity.Country;
import umastar.entity.Customer;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.User;
import umastar.entity.Vehicle;
import umastar.enums.AssignmentRole;
import umastar.enums.CustomerType;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.TransportType;
import umastar.enums.TripStatus;
import umastar.enums.UserStatus;
import umastar.enums.VehicleStatus;
import umastar.enums.VehicleType;
import umastar.exception.ErrorCode;
import umastar.repository.CityRepository;
import umastar.repository.CountryRepository;
import umastar.repository.CustomerRepository;
import umastar.repository.NotificationRepository;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class TripAssignmentControllerIntegrationTest {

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
    private NotificationRepository notificationRepository;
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
    void assignmentEndpointsEnforceSecurityValidationConflictAndConfirmedRemovalNotice() throws Exception {
        // Unauthenticated -> 401
        mockMvc.perform(post("/api/v1/trips/{id}/assignments", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        User coord1 = saveUser("asn-coord1@umastar.test", "Coord Asn 1", Role.FLEET_COORDINATOR, UserStatus.ACTIVE);
        User coord2 = saveUser("asn-coord2@umastar.test", "Coord Asn 2", Role.FLEET_COORDINATOR, UserStatus.ACTIVE);
        User driver1 = saveUser("asn-driver1@umastar.test", "Tài Xế Một", Role.DRIVER, UserStatus.ACTIVE);
        User escort1 = saveUser("asn-escort1@umastar.test", "Escort Một", Role.ESCORT, UserStatus.ACTIVE);
        User inactiveDriver = saveUser("asn-driver-off@umastar.test", "Tài Xế Nghỉ", Role.DRIVER, UserStatus.INACTIVE);
        Customer customer = saveCustomer("asn-cust@umastar.test", "CLB Assignment Test");

        Country country = saveCountry("ZA", "AsnLand");
        City city = saveCity(country, "Osaka");
        Vehicle truck1 = saveVehicle("51A-11111", 4);
        Vehicle truck2 = saveVehicle("51A-22222", 4);

        TransportOrder order1 = saveOrder(customer, country, city, coord1, "ORD-ASN-01");
        TransportOrder order2 = saveOrder(customer, country, city, coord1, "ORD-ASN-02");

        Instant t1Start = Instant.now().plus(2, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        Instant t1End = t1Start.plus(8, ChronoUnit.HOURS);

        // Trip 1 (confirmed=true initially to verify assignment changes clear confirmation)
        Trip trip1 = saveTrip(order1, truck1, coord1, t1Start, t1End, TripStatus.PLANNED, true);
        // Trip 2 touches trip1's end time (boundary overlap test: t2Start == t1End)
        Trip trip2 = saveTrip(order2, truck2, coord1, t1End, t1End.plus(6, ChronoUnit.HOURS), TripStatus.PLANNED, false);
        // Trip 3 non-overlapping window
        Instant t3Start = t1End.plus(10, ChronoUnit.HOURS);
        Instant t3End = t3Start.plus(4, ChronoUnit.HOURS);
        Trip trip3 = saveTrip(order2, truck2, coord1, t3Start, t3End, TripStatus.PLANNED, false);

        String coord1Token = login(coord1.getEmail());
        String coord2Token = login(coord2.getEmail());
        String driverToken = login(driver1.getEmail());

        // Non-coordinator role -> 403
        mockMvc.perform(post("/api/v1/trips/{id}/assignments", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentPayload(driver1.getId(), AssignmentRole.DRIVER)))
                .andExpect(status().isForbidden());

        // Unassigned coordinator -> 403 TRIP_NOT_ASSIGNED_COORDINATOR
        mockMvc.perform(post("/api/v1/trips/{id}/assignments", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentPayload(driver1.getId(), AssignmentRole.DRIVER)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_ASSIGNED_COORDINATOR.getCode()));

        // Missing body fields -> 400 VALIDATION_ERROR
        mockMvc.perform(post("/api/v1/trips/{id}/assignments", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED.getCode()));

        // Role mismatch & inactive user -> 400 TRIP_ASSIGNEE_INVALID
        mockMvc.perform(post("/api/v1/trips/{id}/assignments", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentPayload(escort1.getId(), AssignmentRole.DRIVER)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_ASSIGNEE_INVALID.getCode()));

        mockMvc.perform(post("/api/v1/trips/{id}/assignments", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentPayload(inactiveDriver.getId(), AssignmentRole.DRIVER)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_ASSIGNEE_INVALID.getCode()));

        // Add ESCORT first, then DRIVER -> clears confirmed, returns real UUID ids, DRIVER ordered first
        mockMvc.perform(post("/api/v1/trips/{id}/assignments", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentPayload(escort1.getId(), AssignmentRole.ESCORT)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].assignmentRole").value("ESCORT"))
                .andExpect(jsonPath("$[0].assignedByName").value("Coord Asn 1"));
        assertFalse(tripRepository.findById(trip1.getId()).orElseThrow().isConfirmed());

        String afterDriverJson = mockMvc.perform(post("/api/v1/trips/{id}/assignments", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentPayload(driver1.getId(), AssignmentRole.DRIVER)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].assignmentRole").value("DRIVER"))
                .andExpect(jsonPath("$[0].userId").value(driver1.getId().toString()))
                .andExpect(jsonPath("$[1].assignmentRole").value("ESCORT"))
                .andReturn().getResponse().getContentAsString();
        UUID driverAssignmentId = extractId(afterDriverJson);

        // Duplicate same user + role -> 409 TRIP_ASSIGNEE_ALREADY_ASSIGNED
        mockMvc.perform(post("/api/v1/trips/{id}/assignments", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentPayload(driver1.getId(), AssignmentRole.DRIVER)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_ASSIGNEE_ALREADY_ASSIGNED.getCode()));

        // Assign same driver to touching boundary Trip 2 -> 409 TRIP_ASSIGNEE_SCHEDULE_CONFLICT
        mockMvc.perform(post("/api/v1/trips/{id}/assignments", trip2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentPayload(driver1.getId(), AssignmentRole.DRIVER)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_ASSIGNEE_SCHEDULE_CONFLICT.getCode()));

        // Assign same driver to non-overlapping Trip 3 -> 201 OK
        mockMvc.perform(post("/api/v1/trips/{id}/assignments", trip3.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentPayload(driver1.getId(), AssignmentRole.DRIVER)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(1));

        // Rescheduling Trip 3 onto Trip 1's window fails -> 409 TRIP_ASSIGNEE_SCHEDULE_CONFLICT
        mockMvc.perform(put("/api/v1/trips/{id}", trip3.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "vehicleId": "%s",
                                  "flightNumber": null,
                                  "plannedStart": "%s",
                                  "plannedEnd": "%s"
                                }
                                """.formatted(truck2.getId(), t1Start, t1End)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_ASSIGNEE_SCHEDULE_CONFLICT.getCode()));

        // Re-confirm Trip 1, then remove driver -> clears confirmation and notifies removed driver
        Trip confirmedTrip1 = tripRepository.findById(trip1.getId()).orElseThrow();
        confirmedTrip1.setConfirmed(true);
        confirmedTrip1.setConfirmedAt(Instant.now());
        tripRepository.saveAndFlush(confirmedTrip1);

        mockMvc.perform(delete("/api/v1/trips/{id}/assignments/{assignmentId}", trip1.getId(), driverAssignmentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].assignmentRole").value("ESCORT"));

        assertFalse(tripRepository.findById(trip1.getId()).orElseThrow().isConfirmed());
        var notices = notificationRepository.findByUserId(driver1.getId(), PageRequest.of(0, 10)).getContent();
        assertEquals(1, notices.size());
        assertEquals(NotificationType.ORDER_UPDATE, notices.get(0).getType());

        // Delete unknown assignment or belonging to another trip -> 404 TRIP_ASSIGNMENT_NOT_FOUND
        mockMvc.perform(delete("/api/v1/trips/{id}/assignments/{assignmentId}", trip1.getId(), UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_ASSIGNMENT_NOT_FOUND.getCode()));

        // Cancel Trip 1 -> cannot assign on CANCELLED trip (409 TRIP_NOT_EDITABLE)
        Trip cancelled = tripRepository.findById(trip1.getId()).orElseThrow();
        cancelled.setStatus(TripStatus.CANCELLED);
        tripRepository.saveAndFlush(cancelled);
        mockMvc.perform(post("/api/v1/trips/{id}/assignments", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentPayload(driver1.getId(), AssignmentRole.DRIVER)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_EDITABLE.getCode()));
    }

    private static String assignmentPayload(UUID userId, AssignmentRole role) {
        return """
                {
                  "userId": "%s",
                  "assignmentRole": "%s"
                }
                """.formatted(userId, role.name());
    }

    private Customer saveCustomer(String email, String orgName) {
        User u = saveUser(email, orgName, Role.CUSTOMER, UserStatus.ACTIVE);
        Customer cust = new Customer();
        cust.setUser(u);
        cust.setOrganizationName(orgName);
        cust.setCustomerType(CustomerType.CLUB);
        return customerRepository.saveAndFlush(cust);
    }

    private User saveUser(String email, String fullName, Role role, UserStatus status) {
        User u = new User();
        u.setFullName(fullName);
        u.setEmail(email);
        u.setPhone("0901234567");
        u.setPasswordHash(passwordEncoder.encode("Password1"));
        u.setRole(role);
        u.setStatus(status);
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

    private Vehicle saveVehicle(String plate, int capacity) {
        Vehicle v = new Vehicle();
        v.setVehicleType(VehicleType.HORSE_TRUCK);
        v.setCodeOrPlate(plate);
        v.setCapacityHorses(capacity);
        v.setStatus(VehicleStatus.AVAILABLE);
        return vehicleRepository.saveAndFlush(v);
    }

    private TransportOrder saveOrder(Customer cust, Country country, City city, User coordinator, String code) {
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
        order.setStatus(OrderStatus.READY);
        order.setCoordinator(coordinator);
        return orderRepository.saveAndFlush(order);
    }

    private Trip saveTrip(TransportOrder order, Vehicle vehicle, User plannedBy,
                          Instant start, Instant end, TripStatus status, boolean confirmed) {
        Trip trip = new Trip();
        trip.setOrder(order);
        trip.setVehicle(vehicle);
        trip.setSequenceNo(1);
        trip.setPlannedStart(start);
        trip.setPlannedEnd(end);
        trip.setStatus(status);
        trip.setConfirmed(confirmed);
        trip.setConfirmedAt(confirmed ? Instant.now() : null);
        trip.setPlannedBy(plannedBy);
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

    private static UUID extractId(String json) {
        Matcher matcher = ID_PATTERN.matcher(json);
        assertTrue(matcher.find());
        return UUID.fromString(matcher.group(1));
    }
}
