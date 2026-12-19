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
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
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
import umastar.repository.IncidentRepository;
import umastar.repository.NotificationRepository;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class TripExecutionControllerIntegrationTest {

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
    private TripStatusLogRepository statusLogRepository;
    @Autowired
    private TripLocationLogRepository locationLogRepository;
    @Autowired
    private IncidentRepository incidentRepository;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private CloudinaryProperties cloudinaryProperties;
    @Autowired
    private PasswordEncoder passwordEncoder;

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
    void startTripEnforcesAuthRulesUpdatesOrderVehicleOriginLogAndSupportsSecondLeg() throws Exception {
        mockMvc.perform(post("/api/v1/trips/{id}/start", UUID.randomUUID()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        User coord = saveUser("exec-coord@umastar.test", "Coord Exec", Role.FLEET_COORDINATOR);
        User driver1 = saveUser("exec-driver1@umastar.test", "Tài Xế Exec 1", Role.DRIVER);
        User escort1 = saveUser("exec-escort1@umastar.test", "Escort Exec 1", Role.ESCORT);
        User otherDriver = saveUser("exec-driver2@umastar.test", "Tài Xế Khác", Role.DRIVER);
        Customer customer = saveCustomer("exec-cust@umastar.test", "CLB Exec");

        Country country = saveCountry("ZE", "ExecLand");
        City city = saveCity(country, "Osaka");
        Vehicle truck1 = saveVehicle("51E-11111");
        Vehicle truck2 = saveVehicle("51E-22222");

        TransportOrder order = saveOrder(customer, country, city, coord, "ORD-EXEC-01", OrderStatus.DOC_PROCESSING);
        Instant start = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        Instant end = start.plus(8, ChronoUnit.HOURS);

        // Leg 1 (unconfirmed initially)
        Trip trip1 = saveTripWithStopsAndStaff(order, truck1, coord, driver1, escort1, 1, start, end, false);
        // Leg 2 (already confirmed, uses truck2 + escort1)
        Trip trip2 = saveTripWithStopsAndStaff(order, truck2, coord, otherDriver, escort1, 2,
                end.plus(1, ChronoUnit.HOURS), end.plus(6, ChronoUnit.HOURS), true);

        String coordToken = login(coord.getEmail());
        String driver1Token = login(driver1.getEmail());
        String escort1Token = login(escort1.getEmail());
        String otherDriverToken = login(otherDriver.getEmail());

        // Coordinator role -> 403
        mockMvc.perform(post("/api/v1/trips/{id}/start", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isForbidden());

        // Unassigned driver -> 403 TRIP_NOT_ASSIGNED_STAFF
        mockMvc.perform(post("/api/v1/trips/{id}/start", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherDriverToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_ASSIGNED_STAFF.getCode()));

        // Unconfirmed trip1 -> 409 TRIP_NOT_CONFIRMED
        mockMvc.perform(post("/api/v1/trips/{id}/start", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driver1Token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_CONFIRMED.getCode()));

        // Confirm trip1 -> order still DOC_PROCESSING -> 409 TRIP_ORDER_NOT_READY
        trip1.setConfirmed(true);
        trip1.setConfirmedAt(Instant.now());
        tripRepository.saveAndFlush(trip1);

        mockMvc.perform(post("/api/v1/trips/{id}/start", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driver1Token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_ORDER_NOT_READY.getCode()));

        // Order becomes READY -> startTrip succeeds -> 200 OK
        order.setStatus(OrderStatus.READY);
        orderRepository.saveAndFlush(order);

        mockMvc.perform(post("/api/v1/trips/{id}/start", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driver1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DEPARTED"))
                .andExpect(jsonPath("$.actualStart").isNotEmpty())
                .andExpect(jsonPath("$.vehicle.status").value("IN_USE"));

        Trip persistedTrip1 = tripRepository.findWithDetailsById(trip1.getId()).orElseThrow();
        assertEquals(OrderStatus.IN_TRANSIT, persistedTrip1.getOrder().getStatus());
        assertEquals(VehicleStatus.IN_USE, persistedTrip1.getVehicle().getStatus());
        TripStop origin = persistedTrip1.getStops().stream()
                .filter(s -> s.getStopType() == StopType.ORIGIN)
                .findFirst().orElseThrow();
        assertEquals(StopStatus.ARRIVED, origin.getStatus());
        assertNotNull(origin.getActualDeparture());

        List<TripStatusLog> logs = statusLogRepository.findAll().stream()
                .filter(l -> l.getTrip().getId().equals(trip1.getId()))
                .toList();
        assertEquals(1, logs.size());
        assertEquals(TripLogStatus.DEPARTED, logs.get(0).getStatus());
        assertFalse(logs.get(0).isManual());

        assertEquals(1, notificationRepository.findByUserId(coord.getId(), PageRequest.of(0, 10)).getTotalElements());
        assertEquals(1, notificationRepository.findByUserId(customer.getUser().getId(), PageRequest.of(0, 10)).getTotalElements());

        // Duplicate startTrip -> 409 TRIP_INVALID_STATUS_TRANSITION
        mockMvc.perform(post("/api/v1/trips/{id}/start", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driver1Token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_INVALID_STATUS_TRANSITION.getCode()));

        // Leg 2 starts while order is already IN_TRANSIT -> 200 OK
        mockMvc.perform(post("/api/v1/trips/{id}/start", trip2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + escort1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DEPARTED"))
                .andExpect(jsonPath("$.sequenceNo").value(2));
    }

    @Test
    void reportStatusLogsEnforcesAuthOrderingTimeAndCustomsInPostgres() throws Exception {
        mockMvc.perform(post("/api/v1/trips/{id}/status-logs", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        User coord = saveUser("log-coord@umastar.test", "Coord Log", Role.FLEET_COORDINATOR);
        User otherCoord = saveUser("log-coord2@umastar.test", "Coord Khác", Role.FLEET_COORDINATOR);
        User driver = saveUser("log-driver@umastar.test", "Tài Xế Log", Role.DRIVER);
        User unassigned = saveUser("log-driver2@umastar.test", "Tài Xế Ngoài", Role.DRIVER);
        User escort = saveUser("log-escort@umastar.test", "Escort Log", Role.ESCORT);
        Customer customer = saveCustomer("log-cust@umastar.test", "CLB Log");

        Country country = saveCountry("ZL", "LogLand");
        City city = saveCity(country, "Osaka");
        Vehicle truck = saveVehicle("51L-33333");
        TransportOrder order = saveOrder(customer, country, city, coord, "ORD-LOG-01", OrderStatus.IN_TRANSIT);

        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant start = now.minus(2, ChronoUnit.HOURS);
        Instant end = now.plus(6, ChronoUnit.HOURS);

        Trip trip = new Trip();
        trip.setOrder(order);
        trip.setVehicle(truck);
        trip.setSequenceNo(1);
        trip.setPlannedStart(start);
        trip.setPlannedEnd(end);
        trip.setStatus(TripStatus.DEPARTED);
        trip.setConfirmed(true);
        trip.setConfirmedAt(start);
        trip.setActualStart(start);
        trip.setPlannedBy(coord);

        TripStop origin = stop(trip, 1, StopType.ORIGIN, "Chuồng A", StopStatus.ARRIVED, start);
        TripStop rest = stop(trip, 2, StopType.REST, "Trạm nghỉ B", StopStatus.PENDING, null);
        TripStop customs = stop(trip, 3, StopType.CUSTOMS, "Cửa khẩu C", StopStatus.PENDING, null);
        TripStop dest = stop(trip, 4, StopType.DESTINATION, "Trường đua D", StopStatus.PENDING, null);
        trip.getStops().addAll(List.of(origin, rest, customs, dest));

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
        trip.getAssignments().addAll(List.of(a1, a2));
        trip = tripRepository.saveAndFlush(trip);

        var orderedStops = trip.getStops().stream()
                .sorted(java.util.Comparator.comparingInt(TripStop::getSequenceNo))
                .toList();
        UUID restId = orderedStops.get(1).getId();
        UUID customsId = orderedStops.get(2).getId();
        UUID destId = orderedStops.get(3).getId();

        String coordToken = login(coord.getEmail());
        String otherCoordToken = login(otherCoord.getEmail());
        String driverToken = login(driver.getEmail());
        String unassignedToken = login(unassigned.getEmail());

        // Wrong coordinator / unassigned driver -> 403
        mockMvc.perform(post("/api/v1/trips/{id}/status-logs", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherCoordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "stopId": "%s", "status": "ARRIVED_STOP" }
                                """.formatted(restId)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_ASSIGNED_COORDINATOR.getCode()));

        mockMvc.perform(post("/api/v1/trips/{id}/status-logs", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + unassignedToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "stopId": "%s", "status": "ARRIVED_STOP" }
                                """.formatted(restId)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_ASSIGNED_STAFF.getCode()));

        // Out of order: CUSTOMS before PENDING REST -> 409 TRIP_STOP_OUT_OF_ORDER
        mockMvc.perform(post("/api/v1/trips/{id}/status-logs", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "stopId": "%s", "status": "ARRIVED_STOP" }
                                """.formatted(customsId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_STOP_OUT_OF_ORDER.getCode()));

        // Driver reports REST arrived -> DEPARTED transitions to IN_TRANSIT, stop ARRIVED, manual=false
        String validPhoto = sampleValidImageUrl();
        mockMvc.perform(post("/api/v1/trips/{id}/status-logs", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "stopId": "%s",
                                  "status": "ARRIVED_STOP",
                                  "reportedAt": "%s",
                                  "latitude": 34.70,
                                  "longitude": 135.50,
                                  "photoUrl": "%s",
                                  "note": "Ngựa uống nước tốt"
                                }
                                """.formatted(restId, now.minus(1, ChronoUnit.HOURS), validPhoto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tripStatus").value("IN_TRANSIT"))
                .andExpect(jsonPath("$.stopStatus").value("ARRIVED"))
                .andExpect(jsonPath("$.manual").value(false));

        // Duplicate ARRIVED_STOP -> 409 TRIP_STATUS_LOG_DUPLICATE
        mockMvc.perform(post("/api/v1/trips/{id}/status-logs", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "stopId": "%s", "status": "ARRIVED_STOP" }
                                """.formatted(restId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_STATUS_LOG_DUPLICATE.getCode()));

        // Arrive at CUSTOMS then Coordinator reports CUSTOMS_CLEARED on behalf (manual=true)
        mockMvc.perform(post("/api/v1/trips/{id}/status-logs", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "stopId": "%s", "status": "ARRIVED_STOP", "reportedAt": "%s" }
                                """.formatted(customsId, now.minus(30, ChronoUnit.MINUTES))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stopStatus").value("ARRIVED"));

        mockMvc.perform(post("/api/v1/trips/{id}/status-logs", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "stopId": "%s", "status": "CUSTOMS_CLEARED", "note": "Đã thông quan xong" }
                                """.formatted(customsId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stopStatus").value("CLEARED"))
                .andExpect(jsonPath("$.manual").value(true));

        // Arrive at DESTINATION
        mockMvc.perform(post("/api/v1/trips/{id}/status-logs", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "stopId": "%s", "status": "ARRIVED_STOP" }
                                """.formatted(destId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stopStatus").value("ARRIVED"))
                .andExpect(jsonPath("$.tripStatus").value("IN_TRANSIT"));
    }

    @Test
    void updateLocationPersistsHistoryThrottlesAndRaisesDeviationAndUnexpectedStopIncidentsInPostgres() throws Exception {
        mockMvc.perform(post("/api/v1/trips/{id}/location", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        User manager = saveUser("gps-mgr@umastar.test", "Manager GPS", Role.LOGISTICS_MANAGER);
        User coord = saveUser("gps-coord@umastar.test", "Coord GPS", Role.FLEET_COORDINATOR);
        User driver = saveUser("gps-driver@umastar.test", "Tài Xế GPS", Role.DRIVER);
        User unassigned = saveUser("gps-other@umastar.test", "Tài Xế Ngoài", Role.DRIVER);
        User escort = saveUser("gps-escort@umastar.test", "Escort GPS", Role.ESCORT);
        Customer customer = saveCustomer("gps-cust@umastar.test", "CLB GPS");

        Country country = saveCountry("ZG", "GpsLand");
        City city = saveCity(country, "Osaka");
        Vehicle truck = saveVehicle("51G-44444");
        TransportOrder order = saveOrder(customer, country, city, coord, "ORD-GPS-01", OrderStatus.IN_TRANSIT);

        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant start = now.minus(2, ChronoUnit.HOURS);
        Instant end = now.plus(6, ChronoUnit.HOURS);

        Trip trip = new Trip();
        trip.setOrder(order);
        trip.setVehicle(truck);
        trip.setSequenceNo(1);
        trip.setPlannedStart(start);
        trip.setPlannedEnd(end);
        trip.setStatus(TripStatus.IN_TRANSIT);
        trip.setConfirmed(true);
        trip.setConfirmedAt(start);
        trip.setActualStart(start);
        trip.setPlannedBy(coord);

        TripStop origin = stop(trip, 1, StopType.ORIGIN, "Origin", StopStatus.ARRIVED, start);
        origin.setLatitude(0.0);
        origin.setLongitude(0.0);
        TripStop dest = stop(trip, 2, StopType.DESTINATION, "Dest", StopStatus.PENDING, null);
        dest.setLatitude(0.0);
        dest.setLongitude(2.0);
        trip.getStops().addAll(List.of(origin, dest));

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
        trip.getAssignments().addAll(List.of(a1, a2));
        trip = tripRepository.saveAndFlush(trip);

        // Pre-seed continuous stationary history ~14 min ago (inside 15 min window and within coverage deadline)
        TripLocationLog earlier = new TripLocationLog();
        earlier.setTrip(trip);
        earlier.setLatitude(0.5);
        earlier.setLongitude(1.0);
        earlier.setRecordedAt(now.minus(14, ChronoUnit.MINUTES));
        earlier.setReportedBy(driver);
        locationLogRepository.saveAndFlush(earlier);

        String coordToken = login(coord.getEmail());
        String driverToken = login(driver.getEmail());
        String unassignedToken = login(unassigned.getEmail());

        // Wrong role / unassigned driver -> 403
        mockMvc.perform(post("/api/v1/trips/{id}/location", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "latitude": 0.0, "longitude": 1.0 }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/trips/{id}/location", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + unassignedToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "latitude": 0.0, "longitude": 1.0 }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_ASSIGNED_STAFF.getCode()));

        // Invalid latitude -> 400 VALIDATION_FAILED
        mockMvc.perform(post("/api/v1/trips/{id}/location", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "latitude": 120.0, "longitude": 1.0 }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED.getCode()));

        // Valid location off route & stationary for 16 min -> 200 OK, historyRecorded=true, alerts=[ROUTE_DEVIATION, UNEXPECTED_STOP]
        mockMvc.perform(post("/api/v1/trips/{id}/location", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "latitude": 0.5, "longitude": 1.0, "speedKmh": 0.0, "heading": 90.0 }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.historyRecorded").value(true))
                .andExpect(jsonPath("$.alerts.length()").value(2))
                .andExpect(jsonPath("$.alerts[0]").value("ROUTE_DEVIATION"))
                .andExpect(jsonPath("$.alerts[1]").value("UNEXPECTED_STOP"));

        // Clear persistence context so @Modifying updateLocation's lastLocationAt is visible to next call in same @Transactional test
        entityManager.flush();
        entityManager.clear();

        UUID tripId = trip.getId();
        Trip updatedTrip = tripRepository.findById(tripId).orElseThrow();
        assertEquals(0.5, updatedTrip.getCurrentLat());
        assertEquals(1.0, updatedTrip.getCurrentLng());
        assertNotNull(updatedTrip.getLastLocationAt());
        assertEquals(2, locationLogRepository.findByTripIdAndRecordedAtGreaterThanEqualOrderByRecordedAtAsc(
                tripId, now.minus(1, ChronoUnit.HOURS)).size());
        assertEquals(2, incidentRepository.findAll().stream()
                .filter(i -> i.getTrip().getId().equals(tripId))
                .count());
        assertEquals(2, notificationRepository.findByUserId(coord.getId(), PageRequest.of(0, 10)).getContent().stream()
                .filter(n -> n.getType() == NotificationType.INCIDENT_ALERT).count());
        assertEquals(2, notificationRepository.findByUserId(manager.getId(), PageRequest.of(0, 10)).getContent().stream()
                .filter(n -> n.getType() == NotificationType.INCIDENT_ALERT).count());

        // Immediate repeat within 10s -> 429 TOO_MANY_REQUESTS
        mockMvc.perform(post("/api/v1/trips/{id}/location", trip.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "latitude": 0.5, "longitude": 1.0 }
                                """))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(ErrorCode.TOO_MANY_REQUESTS.getCode()));
    }

    @Test
    void adjustStopStatusEnforcesAuthTransitionsOrderAndSyncsTripLogEnumInPostgres() throws Exception {
        mockMvc.perform(patch("/api/v1/trips/{id}/stops/{stopId}/status", UUID.randomUUID(), UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        User coord = saveUser("adj-coord@umastar.test", "Coord Adj", Role.FLEET_COORDINATOR);
        User driver = saveUser("adj-driver@umastar.test", "Driver Adj", Role.DRIVER);
        User escort = saveUser("adj-escort@umastar.test", "Escort Adj", Role.ESCORT);
        Customer customer = saveCustomer("adj-cust@umastar.test", "CLB Adj");

        Country country = saveCountry("ZJ", "AdjLand");
        City city = saveCity(country, "Osaka");
        Vehicle truck = saveVehicle("51A-77777");
        TransportOrder order = saveOrder(customer, country, city, coord, "ORD-ADJ-01", OrderStatus.IN_TRANSIT);

        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant start = now.minus(2, ChronoUnit.HOURS);
        Instant end = now.plus(6, ChronoUnit.HOURS);

        Trip trip = new Trip();
        trip.setOrder(order);
        trip.setVehicle(truck);
        trip.setSequenceNo(1);
        trip.setPlannedStart(start);
        trip.setPlannedEnd(end);
        trip.setStatus(TripStatus.DEPARTED);
        trip.setConfirmed(true);
        trip.setConfirmedAt(start);
        trip.setActualStart(start);
        trip.setPlannedBy(coord);

        TripStop origin = stop(trip, 1, StopType.ORIGIN, "Origin", StopStatus.ARRIVED, start);
        TripStop rest = stop(trip, 2, StopType.REST, "Trạm nghỉ", StopStatus.PENDING, null);
        TripStop customs = stop(trip, 3, StopType.CUSTOMS, "Cửa khẩu", StopStatus.PENDING, null);
        TripStop dest = stop(trip, 4, StopType.DESTINATION, "Trường đua", StopStatus.PENDING, null);
        trip.getStops().addAll(List.of(origin, rest, customs, dest));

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
        trip.getAssignments().addAll(List.of(a1, a2));
        trip = tripRepository.saveAndFlush(trip);

        var orderedStops = trip.getStops().stream()
                .sorted(java.util.Comparator.comparingInt(TripStop::getSequenceNo))
                .toList();
        UUID originId = orderedStops.get(0).getId();
        UUID restId = orderedStops.get(1).getId();
        UUID customsId = orderedStops.get(2).getId();

        String coordToken = login(coord.getEmail());
        String driverToken = login(driver.getEmail());

        // Driver cannot call manual stop adjustment -> 403
        mockMvc.perform(patch("/api/v1/trips/{id}/stops/{stopId}/status", trip.getId(), restId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "SKIPPED", "reason": "Không có quyền" }
                                """))
                .andExpect(status().isForbidden());

        // Blank reason -> 400 VALIDATION_FAILED
        mockMvc.perform(patch("/api/v1/trips/{id}/stops/{stopId}/status", trip.getId(), restId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "SKIPPED", "reason": "   " }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED.getCode()));

        // ORIGIN cannot be adjusted -> 400 TRIP_STOP_INVALID
        mockMvc.perform(patch("/api/v1/trips/{id}/stops/{stopId}/status", trip.getId(), originId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "PENDING", "reason": "Thử sửa ORIGIN" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_STOP_INVALID.getCode()));

        // Skip REST -> 200 OK, writes STOP_SKIPPED in PostgreSQL (verifies trip_status_logs_status_check synced)
        mockMvc.perform(patch("/api/v1/trips/{id}/stops/{stopId}/status", trip.getId(), restId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "SKIPPED", "reason": "Đi thẳng tới cửa khẩu" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("STOP_SKIPPED"))
                .andExpect(jsonPath("$.stopStatus").value("SKIPPED"))
                .andExpect(jsonPath("$.manual").value(true))
                .andExpect(jsonPath("$.note").value("Đi thẳng tới cửa khẩu"));

        // Arrive CUSTOMS manually -> transitions DEPARTED -> IN_TRANSIT
        mockMvc.perform(patch("/api/v1/trips/{id}/stops/{stopId}/status", trip.getId(), customsId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "ARRIVED", "reason": "Tài xế mất mạng", "occurredAt": "%s" }
                                """.formatted(now.minus(30, ChronoUnit.MINUTES))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARRIVED_STOP"))
                .andExpect(jsonPath("$.stopStatus").value("ARRIVED"))
                .andExpect(jsonPath("$.tripStatus").value("IN_TRANSIT"));

        // Revert CUSTOMS back to PENDING -> writes STOP_REVERTED in PostgreSQL
        mockMvc.perform(patch("/api/v1/trips/{id}/stops/{stopId}/status", trip.getId(), customsId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "PENDING", "reason": "Báo nhầm điểm dừng" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("STOP_REVERTED"))
                .andExpect(jsonPath("$.stopStatus").value("PENDING"))
                .andExpect(jsonPath("$.manual").value(true));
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

    private static TripStop stop(Trip trip, int seq, StopType type, String location, StopStatus status, Instant arrival) {
        TripStop s = new TripStop();
        s.setTrip(trip);
        s.setSequenceNo(seq);
        s.setStopType(type);
        s.setLocationName(location);
        s.setPlannedArrival(Instant.now().plus(seq, ChronoUnit.HOURS));
        s.setStatus(status);
        s.setActualArrival(arrival);
        return s;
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

    private Trip saveTripWithStopsAndStaff(TransportOrder order, Vehicle vehicle, User coord,
                                           User driver, User escort, int sequenceNo,
                                           Instant start, Instant end, boolean confirmed) {
        Trip trip = new Trip();
        trip.setOrder(order);
        trip.setVehicle(vehicle);
        trip.setSequenceNo(sequenceNo);
        trip.setPlannedStart(start);
        trip.setPlannedEnd(end);
        trip.setStatus(TripStatus.PLANNED);
        trip.setConfirmed(confirmed);
        trip.setConfirmedAt(confirmed ? Instant.now() : null);
        trip.setPlannedBy(coord);

        TripStop origin = new TripStop();
        origin.setTrip(trip);
        origin.setSequenceNo(1);
        origin.setStopType(StopType.ORIGIN);
        origin.setLocationName("Chuồng Xuất Phát");
        origin.setLatitude(34.6937);
        origin.setLongitude(135.5023);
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

