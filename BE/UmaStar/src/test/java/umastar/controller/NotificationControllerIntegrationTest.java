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
import umastar.entity.User;
import umastar.entity.Vehicle;
import umastar.enums.CustomerType;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.TransportType;
import umastar.enums.UserStatus;
import umastar.enums.VehicleStatus;
import umastar.enums.VehicleType;
import umastar.exception.ErrorCode;
import umastar.repository.CityRepository;
import umastar.repository.CountryRepository;
import umastar.repository.CustomerRepository;
import umastar.repository.UserRepository;
import umastar.repository.VehicleRepository;
import umastar.service.NotificationService;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class NotificationControllerIntegrationTest {

    private static final Pattern ACCESS_TOKEN_PATTERN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
    private static final Pattern FIRST_ID_PATTERN = Pattern.compile("\"id\":\"([^\"]+)\"");

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private CountryRepository countryRepository;

    @Autowired
    private CityRepository cityRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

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
    void notificationsEnforceAuthIsolationReadAndBulkMarkRead() throws Exception {
        mockMvc.perform(get("/api/v1/notifications"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHORIZED.getCode()));
        mockMvc.perform(get("/api/v1/notifications/unread-count"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/v1/notifications/read-all"))
                .andExpect(status().isUnauthorized());

        User custUser = saveUser("notif.cust@umastar.local", Role.CUSTOMER);
        User driverUser = saveUser("notif.drv@umastar.local", Role.DRIVER);

        String custToken = login("notif.cust@umastar.local");
        String driverToken = login("notif.drv@umastar.local");

        Customer customer = saveCustomer(custUser, "CLB Thông Báo");
        Country vn = saveCountry("NV", "Vietnam Notif Test");
        City hcm = saveCity(vn, "HCMC Notif Test");
        Vehicle truck = saveVehicle("NT-01");
        TransportOrder order = saveOrder(customer, vn, hcm, "ORD-NOTIF-1");
        Trip trip = saveTrip(order, truck);

        notificationService.notify(custUser.getId(), NotificationType.ORDER_UPDATE,
                "Đơn đã tạo", "Đang chờ duyệt");
        notificationService.notifyUsers(List.of(custUser.getId(), driverUser.getId(), custUser.getId()),
                NotificationType.STATUS_UPDATE, "Chuyến đã sẵn sàng", "Khởi hành đúng giờ",
                order.getId(), trip.getId());
        entityManager.flush();
        entityManager.clear();

        // Customer sees only own 2 unread notifications (with orderId/tripId populated when present)
        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(2));

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));

        String custListJson = mockMvc.perform(get("/api/v1/notifications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[*].orderId", hasItem(order.getId().toString())))
                .andExpect(jsonPath("$.content[*].tripId", hasItem(trip.getId().toString())))
                .andReturn().getResponse().getContentAsString();
        UUID firstCustNotifId = extractFirstId(custListJson);

        String driverListJson = mockMvc.perform(get("/api/v1/notifications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andReturn().getResponse().getContentAsString();
        UUID driverNotifId = extractFirstId(driverListJson);

        // Customer cannot mark Driver's notification as read
        mockMvc.perform(patch("/api/v1/notifications/{id}/read", driverNotifId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.NOTIFICATION_NOT_FOUND.getCode()));

        // Customer marks first notification as read + idempotent second call preserves readAt
        String markedJson = mockMvc.perform(patch("/api/v1/notifications/{id}/read", firstCustNotifId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true))
                .andExpect(jsonPath("$.readAt").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        String secondMarkedJson = mockMvc.perform(patch("/api/v1/notifications/{id}/read", firstCustNotifId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true))
                .andReturn().getResponse().getContentAsString();
        assertEquals(extractJsonField(markedJson, "readAt"), extractJsonField(secondMarkedJson, "readAt"));

        // unreadOnly filter returns only remaining 1 unread notification
        mockMvc.perform(get("/api/v1/notifications")
                        .param("unreadOnly", "true")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));

        // Mark-all updates only Customer's remaining unread (1) and leaves Driver's unread untouched (1)
        mockMvc.perform(patch("/api/v1/notifications/read-all")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedCount").value(1));

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));
    }

    private User saveUser(String email, Role role) {
        User u = new User();
        u.setFullName("Notif Tester");
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Password1"));
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        u.setEmailVerified(true);
        return userRepository.saveAndFlush(u);
    }

    private Customer saveCustomer(User user, String orgName) {
        Customer cust = new Customer();
        cust.setUser(user);
        cust.setOrganizationName(orgName);
        cust.setCustomerType(CustomerType.CLUB);
        return customerRepository.saveAndFlush(cust);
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
        city.setTimezone("Asia/Ho_Chi_Minh");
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

    private TransportOrder saveOrder(Customer customer, Country country, City city, String code) {
        TransportOrder order = new TransportOrder();
        order.setOrderCode(code);
        order.setCustomer(customer);
        order.setOriginCountry(country);
        order.setOriginCity(city);
        order.setDestCountry(country);
        order.setDestCity(city);
        order.setTransportType(TransportType.DOMESTIC);
        order.setRequestedDeparture(Instant.now().plus(3, ChronoUnit.DAYS));
        order.setHorseCount(1);
        order.setStatus(OrderStatus.APPROVED);
        entityManager.persist(order);
        return order;
    }

    private Trip saveTrip(TransportOrder order, Vehicle vehicle) {
        Trip trip = new Trip();
        trip.setOrder(order);
        trip.setVehicle(vehicle);
        entityManager.persist(trip);
        return trip;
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

    private static UUID extractFirstId(String json) {
        Matcher matcher = FIRST_ID_PATTERN.matcher(json);
        assertTrue(matcher.find());
        return UUID.fromString(matcher.group(1));
    }

    private static String extractJsonField(String json, String fieldName) {
        Matcher matcher = Pattern.compile("\"" + fieldName + "\":\"([^\"]+)\"").matcher(json);
        assertTrue(matcher.find());
        return matcher.group(1);
    }
}

