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
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.User;
import umastar.entity.Vehicle;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class TripStopControllerIntegrationTest {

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
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void stopEndpointsPersistInPostgresAndEnforceAuthOrderingAndFlushSafety() throws Exception {
        // Unauthenticated -> 401
        mockMvc.perform(post("/api/v1/trips/{id}/stops", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        User coord1 = saveUser("stop-coord1@umastar.test", "Coord Stop 1", Role.FLEET_COORDINATOR);
        User coord2 = saveUser("stop-coord2@umastar.test", "Coord Stop 2", Role.FLEET_COORDINATOR);
        Customer customer = saveCustomer("stop-cust@umastar.test", "CLB Stop Test");
        Country jp = saveCountry("ZS", "StopLand");
        City osaka = saveCity(jp, "Osaka");
        Vehicle truck = saveVehicle("51S-99999", 4);

        TransportOrder order = saveOrder(customer, jp, osaka, coord1, "ORD-STOP-01");
        Instant start = Instant.now().plus(2, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        Instant end = start.plus(12, ChronoUnit.HOURS);

        Trip trip = new Trip();
        trip.setOrder(order);
        trip.setVehicle(truck);
        trip.setSequenceNo(1);
        trip.setPlannedStart(start);
        trip.setPlannedEnd(end);
        trip.setStatus(TripStatus.PLANNED);
        trip.setConfirmed(true);
        trip.setConfirmedAt(Instant.now());
        trip.setPlannedBy(coord1);
        trip = tripRepository.saveAndFlush(trip);

        String coord1Token = login(coord1.getEmail());
        String coord2Token = login(coord2.getEmail());
        String customerToken = login(customer.getUser().getEmail());

        // Non-coordinator role -> 403
        mockMvc.perform(post("/api/v1/trips/{id}/stops", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stopPayload(StopType.ORIGIN, null, "Chuồng A", osaka.getId(), start, null, null)))
                .andExpect(status().isForbidden());

        // Different coordinator -> 403 TRIP_NOT_ASSIGNED_COORDINATOR
        mockMvc.perform(post("/api/v1/trips/{id}/stops", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stopPayload(StopType.ORIGIN, null, "Chuồng A", osaka.getId(), start, null, null)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_ASSIGNED_COORDINATOR.getCode()));

        // Add ORIGIN -> 201 and clears confirmed=true
        String s1Json = mockMvc.perform(post("/api/v1/trips/{id}/stops", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stopPayload(StopType.ORIGIN, null, "Chuồng A", osaka.getId(),
                                start, start.plus(15, ChronoUnit.MINUTES), null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].sequenceNo").value(1))
                .andExpect(jsonPath("$[0].cityName").value("Osaka"))
                .andReturn().getResponse().getContentAsString();
        UUID originId = extractId(s1Json);
        assertFalse(tripRepository.findById(trip.getId()).orElseThrow().isConfirmed());

        // Add DESTINATION
        String sDestJson = mockMvc.perform(post("/api/v1/trips/{id}/stops", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stopPayload(StopType.DESTINATION, null, "Trường đua Hanshin", osaka.getId(),
                                end, null, null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].sequenceNo").value(2))
                .andReturn().getResponse().getContentAsString();
        UUID destId = extractLastId(sDestJson);

        // Add REST & CUSTOMS -> inserted before DESTINATION (renumbered cleanly)
        mockMvc.perform(post("/api/v1/trips/{id}/stops", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stopPayload(StopType.REST, null, "Trạm nghỉ Kyoto", null,
                                start.plus(3, ChronoUnit.HOURS), start.plus(4, ChronoUnit.HOURS), null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[1].stopType").value("REST"))
                .andExpect(jsonPath("$[2].stopType").value("DESTINATION"));

        String afterCustomsJson = mockMvc.perform(post("/api/v1/trips/{id}/stops", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stopPayload(StopType.CUSTOMS, null, "Cửa khẩu Kobe", null,
                                start.plus(6, ChronoUnit.HOURS), start.plus(7, ChronoUnit.HOURS), 3)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].stopType").value("ORIGIN"))
                .andExpect(jsonPath("$[1].stopType").value("REST"))
                .andExpect(jsonPath("$[2].stopType").value("CUSTOMS"))
                .andExpect(jsonPath("$[3].stopType").value("DESTINATION"))
                .andReturn().getResponse().getContentAsString();

        var orderedStops = tripRepository.findWithDetailsById(trip.getId()).orElseThrow().getStops().stream()
                .sorted(java.util.Comparator.comparingInt(umastar.entity.TripStop::getSequenceNo))
                .toList();
        UUID restId = orderedStops.get(1).getId();
        UUID customsId = orderedStops.get(2).getId();
        assertEquals(4, orderedStops.size());
        assertTrue(afterCustomsJson.contains(customsId.toString()));

        // Update stop -> PUT replaces type & details while preserving sequenceNo
        mockMvc.perform(put("/api/v1/trips/{id}/stops/{stopId}", trip.getId(), restId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stopPayload(StopType.OTHER, "Kiểm tra thú y", "Trạm thú y Kobe", osaka.getId(),
                                start.plus(2, ChronoUnit.HOURS), start.plus(3, ChronoUnit.HOURS), 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].sequenceNo").value(2))
                .andExpect(jsonPath("$[1].stopType").value("OTHER"))
                .andExpect(jsonPath("$[1].customTypeName").value("Kiểm tra thú y"));

        // Reorder intermediate stops (CUSTOMS before OTHER) with updated times
        mockMvc.perform(patch("/api/v1/trips/{id}/stops/reorder", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "stops": [
                                    { "stopId": "%s" },
                                    { "stopId": "%s", "plannedArrival": "%s", "plannedDeparture": "%s" },
                                    { "stopId": "%s", "plannedArrival": "%s", "plannedDeparture": "%s" },
                                    { "stopId": "%s" }
                                  ]
                                }
                                """.formatted(
                                originId,
                                customsId, start.plus(2, ChronoUnit.HOURS), start.plus(3, ChronoUnit.HOURS),
                                restId, start.plus(5, ChronoUnit.HOURS), start.plus(6, ChronoUnit.HOURS),
                                destId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(originId.toString()))
                .andExpect(jsonPath("$[1].id").value(customsId.toString()))
                .andExpect(jsonPath("$[1].sequenceNo").value(2))
                .andExpect(jsonPath("$[2].id").value(restId.toString()))
                .andExpect(jsonPath("$[2].sequenceNo").value(3))
                .andExpect(jsonPath("$[3].id").value(destId.toString()))
                .andExpect(jsonPath("$[3].sequenceNo").value(4));

        // Delete middle stop (seq 2) in real Postgres -> verifies DELETE flushes before renumber UPDATE (uk_trip_stop_seq)
        mockMvc.perform(delete("/api/v1/trips/{id}/stops/{stopId}", trip.getId(), customsId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].sequenceNo").value(1))
                .andExpect(jsonPath("$[1].sequenceNo").value(2))
                .andExpect(jsonPath("$[1].id").value(restId.toString()))
                .andExpect(jsonPath("$[2].sequenceNo").value(3))
                .andExpect(jsonPath("$[2].id").value(destId.toString()));

        // Delete non-existent stop -> 404 TRIP_STOP_NOT_FOUND
        mockMvc.perform(delete("/api/v1/trips/{id}/stops/{stopId}", trip.getId(), UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coord1Token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_STOP_NOT_FOUND.getCode()));
    }

    private static String stopPayload(StopType type, String customTypeName, String locationName, UUID cityId,
                                      Instant arrival, Instant departure, Integer seq) {
        return """
                {
                  "stopType": "%s",
                  "customTypeName": %s,
                  "locationName": "%s",
                  "cityId": %s,
                  "latitude": 34.6937,
                  "longitude": 135.5023,
                  "plannedArrival": "%s",
                  "plannedDeparture": %s,
                  "sequenceNo": %s
                }
                """.formatted(
                type.name(),
                customTypeName == null ? "null" : "\"" + customTypeName + "\"",
                locationName,
                cityId == null ? "null" : "\"" + cityId + "\"",
                arrival,
                departure == null ? "null" : "\"" + departure + "\"",
                seq == null ? "null" : seq);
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

    private static UUID extractLastId(String json) {
        Matcher matcher = ID_PATTERN.matcher(json);
        UUID last = null;
        while (matcher.find()) {
            last = UUID.fromString(matcher.group(1));
        }
        assertTrue(last != null);
        return last;
    }
}

