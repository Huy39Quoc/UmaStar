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
import umastar.enums.HorseSex;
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
import umastar.repository.HorseRepository;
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

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class MyTripControllerIntegrationTest {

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
    private HorseRepository horseRepository;
    @Autowired
    private TransportOrderRepository orderRepository;
    @Autowired
    private OrderHorseRepository orderHorseRepository;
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
    void myTripsEndpointsIsolateAssigneesFilterStatusAndReturnStopsHorsesTeammates() throws Exception {
        mockMvc.perform(get("/api/v1/my/trips"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        User coord = saveUser("mytrip-coord@umastar.test", "Coord MyTrip", Role.FLEET_COORDINATOR);
        User driver1 = saveUser("mytrip-driver1@umastar.test", "Tài Xế 1", Role.DRIVER);
        User escort1 = saveUser("mytrip-escort1@umastar.test", "Escort 1", Role.ESCORT);
        User otherDriver = saveUser("mytrip-driver2@umastar.test", "Tài Xế Khác", Role.DRIVER);
        Customer customer = saveCustomer("mytrip-cust@umastar.test", "CLB MyTrip");

        Country jp = saveCountry("ZM", "MyTripLand");
        City kyoto = saveCity(jp, "Kyoto");
        Vehicle truck = saveVehicle("51M-77777", 4);

        Horse h1 = saveHorse(customer, "Gold Ship", "MC-MY-01", "Dễ kích động");
        Horse h2 = saveHorse(customer, "Kitasan Black", "MC-MY-02", "Cỏ timothy");

        TransportOrder order1 = saveOrder(customer, jp, kyoto, coord, "ORD-MY-01", 2);
        saveOrderHorse(order1, h2, "B2", "Kiểm tra dây cương", "Tốt");
        saveOrderHorse(order1, h1, "A1", "Không chiếu đèn mạnh", "Hơi căng thẳng");

        TransportOrder order2 = saveOrder(customer, jp, kyoto, coord, "ORD-MY-02", 1);
        saveOrderHorse(order2, h1, "C1", "Uống điện giải", "Bình thường");

        Instant t1Start = Instant.now().plus(2, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        Instant t1End = t1Start.plus(8, ChronoUnit.HOURS);
        Instant t2Start = t1Start.plus(3, ChronoUnit.DAYS);
        Instant t2End = t2Start.plus(6, ChronoUnit.HOURS);

        // Trip 1 (PLANNED, confirmed=true) assigned to driver1 + escort1 with 2 stops & 2 horses
        Trip trip1 = new Trip();
        trip1.setOrder(order1);
        trip1.setVehicle(truck);
        trip1.setSequenceNo(1);
        trip1.setPlannedStart(t1Start);
        trip1.setPlannedEnd(t1End);
        trip1.setStatus(TripStatus.PLANNED);
        trip1.setConfirmed(true);
        trip1.setConfirmedAt(Instant.now());
        trip1.setPlannedBy(coord);

        TripStop s1 = new TripStop();
        s1.setTrip(trip1);
        s1.setSequenceNo(1);
        s1.setStopType(StopType.ORIGIN);
        s1.setLocationName("Chuồng Kyoto");
        s1.setCity(kyoto);
        s1.setPlannedArrival(t1Start);
        TripStop s2 = new TripStop();
        s2.setTrip(trip1);
        s2.setSequenceNo(2);
        s2.setStopType(StopType.DESTINATION);
        s2.setLocationName("Trường Đua Kyoto");
        s2.setCity(kyoto);
        s2.setPlannedArrival(t1End);
        trip1.getStops().add(s1);
        trip1.getStops().add(s2);

        TripAssignment a1 = new TripAssignment();
        a1.setTrip(trip1);
        a1.setUser(driver1);
        a1.setAssignmentRole(AssignmentRole.DRIVER);
        a1.setAssignedBy(coord);
        TripAssignment a2 = new TripAssignment();
        a2.setTrip(trip1);
        a2.setUser(escort1);
        a2.setAssignmentRole(AssignmentRole.ESCORT);
        a2.setAssignedBy(coord);
        trip1.getAssignments().add(a1);
        trip1.getAssignments().add(a2);
        trip1 = tripRepository.saveAndFlush(trip1);

        // Trip 2 (CANCELLED, confirmed=false, later plannedStart) assigned to driver1 -> appears first in DESC sort
        Trip trip2 = new Trip();
        trip2.setOrder(order2);
        trip2.setVehicle(truck);
        trip2.setSequenceNo(1);
        trip2.setPlannedStart(t2Start);
        trip2.setPlannedEnd(t2End);
        trip2.setStatus(TripStatus.CANCELLED);
        trip2.setCancelReason("Thay lịch giải");
        trip2.setConfirmed(false);
        trip2.setPlannedBy(coord);
        TripAssignment a3 = new TripAssignment();
        a3.setTrip(trip2);
        a3.setUser(driver1);
        a3.setAssignmentRole(AssignmentRole.DRIVER);
        a3.setAssignedBy(coord);
        trip2.getAssignments().add(a3);
        trip2 = tripRepository.saveAndFlush(trip2);

        String coordToken = login(coord.getEmail());
        String driver1Token = login(driver1.getEmail());
        String escort1Token = login(escort1.getEmail());
        String otherDriverToken = login(otherDriver.getEmail());

        // Non-DRIVER/ESCORT role -> 403
        mockMvc.perform(get("/api/v1/my/trips")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isForbidden());

        // driver1 sees both assigned trips (plannedStart DESC -> trip2 first, trip1 second)
        mockMvc.perform(get("/api/v1/my/trips")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driver1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].id").value(trip2.getId().toString()))
                .andExpect(jsonPath("$.content[0].confirmed").value(false))
                .andExpect(jsonPath("$.content[0].horseCount").value(1))
                .andExpect(jsonPath("$.content[1].id").value(trip1.getId().toString()))
                .andExpect(jsonPath("$.content[1].myRole").value("DRIVER"))
                .andExpect(jsonPath("$.content[1].horseCount").value(2));

        // Status filter PLANNED -> only trip1
        mockMvc.perform(get("/api/v1/my/trips").param("status", "PLANNED")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driver1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(trip1.getId().toString()));

        // Other unassigned driver sees empty list and gets 404 on detail
        mockMvc.perform(get("/api/v1/my/trips")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherDriverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/v1/my/trips/{id}", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherDriverToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.TRIP_NOT_FOUND.getCode()));

        // Escort inspects trip1 detail -> ordered stops, horses with stallNumber, driver teammate (excludes escort self)
        mockMvc.perform(get("/api/v1/my/trips/{id}", trip1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + escort1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.myRole").value("ESCORT"))
                .andExpect(jsonPath("$.stops.length()").value(2))
                .andExpect(jsonPath("$.stops[0].cityName").value("Kyoto"))
                .andExpect(jsonPath("$.horses.length()").value(2))
                .andExpect(jsonPath("$.horses[0].stallNumber").value("A1"))
                .andExpect(jsonPath("$.horses[0].name").value("Gold Ship"))
                .andExpect(jsonPath("$.horses[1].stallNumber").value("B2"))
                .andExpect(jsonPath("$.teammates.length()").value(1))
                .andExpect(jsonPath("$.teammates[0].userId").value(driver1.getId().toString()))
                .andExpect(jsonPath("$.teammates[0].assignmentRole").value("DRIVER"));

        // driver1 inspects cancelled trip2 -> cancelReason returned
        mockMvc.perform(get("/api/v1/my/trips/{id}", trip2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driver1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelReason").value("Thay lịch giải"));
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
        u.setPhone("0901234567");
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

    private Horse saveHorse(Customer cust, String name, String microchip, String healthNotes) {
        Horse h = new Horse();
        h.setCustomer(cust);
        h.setName(name);
        h.setMicrochipNo(microchip);
        h.setBreed("Thoroughbred");
        h.setSex(HorseSex.STALLION);
        h.setColor("Chestnut");
        h.setHealthNotes(healthNotes);
        return horseRepository.saveAndFlush(h);
    }

    private TransportOrder saveOrder(Customer cust, Country country, City city, User coordinator,
                                     String code, int horseCount) {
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
        order.setStatus(OrderStatus.READY);
        order.setCoordinator(coordinator);
        return orderRepository.saveAndFlush(order);
    }

    private void saveOrderHorse(TransportOrder order, Horse horse, String stall, String specialNote, String preNote) {
        OrderHorse oh = new OrderHorse();
        oh.setOrder(order);
        oh.setHorse(horse);
        oh.setStallNumber(stall);
        oh.setSpecialNote(specialNote);
        oh.setPreTransportNote(preNote);
        orderHorseRepository.saveAndFlush(oh);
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

