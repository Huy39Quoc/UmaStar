package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.config.OrderProperties;
import umastar.dto.request.CreateOrderHorseRequest;
import umastar.dto.request.CreateOrderRequest;
import umastar.dto.response.OrderResponse;
import umastar.entity.City;
import umastar.entity.Country;
import umastar.entity.Customer;
import umastar.entity.Horse;
import umastar.entity.TransportOrder;
import umastar.entity.User;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.TransportType;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.OrderMapper;
import umastar.repository.CityRepository;
import umastar.repository.CountryRepository;
import umastar.repository.CustomerRepository;
import umastar.repository.HorseRepository;
import umastar.repository.OrderHorseRepository;
import umastar.repository.TransportOrderRepository;
import umastar.statemachine.OrderStateMachine;
import umastar.storage.StoredImageUrlPolicy;
import umastar.util.OrderCodeGenerator;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");
    private static final String VALID_URL = "images/2026/12/" + UUID.randomUUID() + ".jpg";

    @Mock
    private TransportOrderRepository orderRepository;
    @Mock
    private OrderHorseRepository orderHorseRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private CountryRepository countryRepository;
    @Mock
    private CityRepository cityRepository;
    @Mock
    private HorseRepository horseRepository;
    @Mock
    private OrderCodeGenerator orderCodeGenerator;
    @Mock
    private StoredImageUrlPolicy imageUrlPolicy;

    private OrderServiceImpl service() {
        OrderProperties props = new OrderProperties();
        props.setMinAdvanceDays(3);
        return new OrderServiceImpl(orderRepository, orderHorseRepository, customerRepository, countryRepository,
                cityRepository, horseRepository, new OrderMapper(), orderCodeGenerator, imageUrlPolicy, props,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void createOrderValidatesSchedulePhotoRouteAndOwnership() {
        UUID userId = UUID.randomUUID();
        Customer cust = customer(UUID.randomUUID(), userId);
        UUID horseId = UUID.randomUUID();
        when(customerRepository.findByUserId(userId)).thenReturn(Optional.of(cust));

        Instant tooSoon = NOW.plus(2, ChronoUnit.DAYS);
        CreateOrderRequest soonReq = new CreateOrderRequest(UUID.randomUUID(), UUID.randomUUID(), null,
                UUID.randomUUID(), UUID.randomUUID(), null, tooSoon, tooSoon.plus(1, ChronoUnit.DAYS), null,
                List.of(new CreateOrderHorseRequest(horseId, null, null, List.of(VALID_URL))));
        AppException soonEx = assertThrows(AppException.class, () -> service().createOrder(userId, soonReq));
        assertEquals(ErrorCode.ORDER_INVALID_SCHEDULE, soonEx.getErrorCode());

        Instant validDep = NOW.plus(4, ChronoUnit.DAYS);
        CreateOrderRequest badArrReq = new CreateOrderRequest(UUID.randomUUID(), UUID.randomUUID(), null,
                UUID.randomUUID(), UUID.randomUUID(), null, validDep, validDep, null,
                List.of(new CreateOrderHorseRequest(horseId, null, null, List.of(VALID_URL))));
        assertEquals(ErrorCode.ORDER_INVALID_SCHEDULE,
                assertThrows(AppException.class, () -> service().createOrder(userId, badArrReq)).getErrorCode());

        when(imageUrlPolicy.isValid("bad-url")).thenReturn(false);
        CreateOrderRequest badUrlReq = new CreateOrderRequest(UUID.randomUUID(), UUID.randomUUID(), null,
                UUID.randomUUID(), UUID.randomUUID(), null, validDep, validDep.plus(1, ChronoUnit.DAYS), null,
                List.of(new CreateOrderHorseRequest(horseId, null, null, List.of("bad-url"))));
        assertEquals(ErrorCode.ORDER_INVALID_PHOTO_URL,
                assertThrows(AppException.class, () -> service().createOrder(userId, badUrlReq)).getErrorCode());
    }

    @Test
    void createOrderDetectsConflictsAndPersistsDomesticOrder() {
        UUID userId = UUID.randomUUID();
        Customer cust = customer(UUID.randomUUID(), userId);
        Country vn = country(UUID.randomUUID(), "VN", true, false);
        City hcm = city(UUID.randomUUID(), vn, "HCMC");
        City hn = city(UUID.randomUUID(), vn, "Hanoi");
        Horse horse = horse(UUID.randomUUID(), cust, "Shadow");

        Instant dep = NOW.plus(5, ChronoUnit.DAYS);
        Instant arr = NOW.plus(7, ChronoUnit.DAYS);

        when(customerRepository.findByUserId(userId)).thenReturn(Optional.of(cust));
        when(imageUrlPolicy.isValid(VALID_URL)).thenReturn(true);
        when(countryRepository.findById(vn.getId())).thenReturn(Optional.of(vn));
        when(cityRepository.findById(hcm.getId())).thenReturn(Optional.of(hcm));
        when(cityRepository.findById(hn.getId())).thenReturn(Optional.of(hn));
        when(horseRepository.findAllById(anyCollection())).thenReturn(List.of(horse));

        CreateOrderRequest req = new CreateOrderRequest(
                vn.getId(), hcm.getId(), "Q7", vn.getId(), hn.getId(), "Mỹ Đình",
                dep, arr, "Giữ yên tĩnh",
                List.of(new CreateOrderHorseRequest(horse.getId(), "Khỏe", "Ăn cỏ khô", List.of(VALID_URL))));

        when(orderHorseRepository.findHorseIdsWithOverlappingOrders(
                anyCollection(), eq(OrderStateMachine.ACTIVE_STATUSES), eq(dep), eq(arr)))
                .thenReturn(List.of(horse.getId()));
        assertEquals(ErrorCode.ORDER_HORSE_SCHEDULE_CONFLICT,
                assertThrows(AppException.class, () -> service().createOrder(userId, req)).getErrorCode());

        when(orderHorseRepository.findHorseIdsWithOverlappingOrders(
                anyCollection(), eq(OrderStateMachine.ACTIVE_STATUSES), eq(dep), eq(arr)))
                .thenReturn(List.of());
        when(orderCodeGenerator.next()).thenReturn("ORD-20261205-ABC123");
        when(orderRepository.existsByOrderCode("ORD-20261205-ABC123")).thenReturn(false);
        when(orderRepository.saveAndFlush(any(TransportOrder.class))).thenAnswer(inv -> {
            TransportOrder o = inv.getArgument(0);
            o.setId(UUID.randomUUID());
            return o;
        });

        OrderResponse res = service().createOrder(userId, req);
        assertEquals("ORD-20261205-ABC123", res.orderCode());
        assertEquals(TransportType.DOMESTIC, res.transportType());
        assertEquals(OrderStatus.PENDING, res.status());
        assertEquals(1, res.horseCount());
        assertEquals(1, res.horses().size());
    }

    @Test
    void getOrderEnforcesCustomerIsolation() {
        UUID userId = UUID.randomUUID();
        Customer cust = customer(UUID.randomUUID(), userId);
        Customer other = customer(UUID.randomUUID(), UUID.randomUUID());
        Country vn = country(UUID.randomUUID(), "VN", true, false);
        TransportOrder foreign = new TransportOrder();
        foreign.setId(UUID.randomUUID());
        foreign.setOrderCode("ORD-OTHER");
        foreign.setCustomer(other);
        foreign.setOriginCountry(vn);
        foreign.setOriginCity(city(UUID.randomUUID(), vn, "HCMC"));
        foreign.setDestCountry(vn);
        foreign.setDestCity(city(UUID.randomUUID(), vn, "Hanoi"));
        foreign.setTransportType(TransportType.DOMESTIC);

        when(orderRepository.findWithDetailsById(foreign.getId())).thenReturn(Optional.of(foreign));
        when(customerRepository.findByUserId(userId)).thenReturn(Optional.of(cust));

        assertEquals(ErrorCode.ORDER_NOT_FOUND,
                assertThrows(AppException.class, () -> service().getOrder(userId, Role.CUSTOMER, foreign.getId()))
                        .getErrorCode());
        assertEquals("ORD-OTHER",
                service().getOrder(UUID.randomUUID(), Role.LOGISTICS_MANAGER, foreign.getId()).orderCode());
    }

    private static Customer customer(UUID custId, UUID userId) {
        User u = new User();
        u.setId(userId);
        Customer c = new Customer();
        c.setId(custId);
        c.setUser(u);
        c.setOrganizationName("CLB Test");
        return c;
    }

    private static Country country(UUID id, String iso, boolean home, boolean partner) {
        Country c = new Country();
        c.setId(id);
        c.setIsoCode(iso);
        c.setName(iso);
        c.setHomeCountry(home);
        c.setPartner(partner);
        c.setActive(true);
        return c;
    }

    private static City city(UUID id, Country country, String name) {
        City city = new City();
        city.setId(id);
        city.setCountry(country);
        city.setName(name);
        city.setTimezone("Asia/Ho_Chi_Minh");
        city.setActive(true);
        return city;
    }

    private static Horse horse(UUID id, Customer owner, String name) {
        Horse h = new Horse();
        h.setId(id);
        h.setCustomer(owner);
        h.setName(name);
        h.setMicrochipNo("123456789012345");
        return h;
    }
}

