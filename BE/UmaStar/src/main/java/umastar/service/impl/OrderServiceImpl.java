package umastar.service.impl;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.config.OrderProperties;
import umastar.dto.request.CancelOrderRequest;
import umastar.dto.request.CreateOrderHorseRequest;
import umastar.dto.request.CreateOrderRequest;
import umastar.dto.response.OrderResponse;
import umastar.dto.response.OrderSummaryResponse;
import umastar.dto.response.PageResponse;
import umastar.entity.City;
import umastar.entity.Country;
import umastar.entity.Customer;
import umastar.entity.Horse;
import umastar.entity.OrderHorse;
import umastar.entity.TransportOrder;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.User;
import umastar.enums.NotificationType;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.TransportType;
import umastar.enums.TripStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.OrderMapper;
import umastar.repository.CityRepository;
import umastar.repository.CountryRepository;
import umastar.repository.CustomerRepository;
import umastar.repository.HorseRepository;
import umastar.repository.OrderHorseRepository;
import umastar.repository.TransportOrderRepository;
import umastar.repository.TripRepository;
import umastar.repository.UserRepository;
import umastar.service.NotificationService;
import umastar.service.OrderService;
import umastar.statemachine.OrderStateMachine;
import umastar.storage.StoredImageUrlPolicy;
import umastar.util.InputNormalizer;
import umastar.util.OrderCodeGenerator;
import umastar.util.PageableFactory;
import umastar.util.SqlLike;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OrderServiceImpl implements OrderService {

    private static final int MAX_CODE_ATTEMPTS = 5;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("createdAt", "requestedDeparture", "orderCode", "status");

    private final TransportOrderRepository orderRepository;
    private final OrderHorseRepository orderHorseRepository;
    private final CustomerRepository customerRepository;
    private final CountryRepository countryRepository;
    private final CityRepository cityRepository;
    private final HorseRepository horseRepository;
    private final OrderMapper orderMapper;
    private final OrderCodeGenerator orderCodeGenerator;
    private final StoredImageUrlPolicy imageUrlPolicy;
    private final OrderProperties orderProperties;
    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final TripRepository tripRepository;
    private final Clock clock;

    @Autowired
    public OrderServiceImpl(TransportOrderRepository orderRepository,
                            OrderHorseRepository orderHorseRepository,
                            CustomerRepository customerRepository,
                            CountryRepository countryRepository,
                            CityRepository cityRepository,
                            HorseRepository horseRepository,
                            OrderMapper orderMapper,
                            OrderCodeGenerator orderCodeGenerator,
                            StoredImageUrlPolicy imageUrlPolicy,
                            OrderProperties orderProperties,
                            NotificationService notificationService,
                            UserRepository userRepository,
                            TripRepository tripRepository) {
        this(orderRepository, orderHorseRepository, customerRepository, countryRepository, cityRepository,
                horseRepository, orderMapper, orderCodeGenerator, imageUrlPolicy, orderProperties,
                notificationService, userRepository, tripRepository, Clock.systemUTC());
    }

    OrderServiceImpl(TransportOrderRepository orderRepository,
                     OrderHorseRepository orderHorseRepository,
                     CustomerRepository customerRepository,
                     CountryRepository countryRepository,
                     CityRepository cityRepository,
                     HorseRepository horseRepository,
                     OrderMapper orderMapper,
                     OrderCodeGenerator orderCodeGenerator,
                     StoredImageUrlPolicy imageUrlPolicy,
                     OrderProperties orderProperties,
                     NotificationService notificationService,
                     UserRepository userRepository,
                     TripRepository tripRepository,
                     Clock clock) {
        this.orderRepository = orderRepository;
        this.orderHorseRepository = orderHorseRepository;
        this.customerRepository = customerRepository;
        this.countryRepository = countryRepository;
        this.cityRepository = cityRepository;
        this.horseRepository = horseRepository;
        this.orderMapper = orderMapper;
        this.orderCodeGenerator = orderCodeGenerator;
        this.imageUrlPolicy = imageUrlPolicy;
        this.orderProperties = orderProperties;
        this.notificationService = notificationService;
        this.userRepository = userRepository;
        this.tripRepository = tripRepository;
        this.clock = clock;
    }

    /**
     * Mọi kiểm tra chạy trước khi ghi dữ liệu. Hai yêu cầu cùng lúc đặt cùng một con ngựa có thể cùng vượt qua kiểm tra
     * trùng lịch; đây là giới hạn đã biết, nhân viên sẽ thấy khi duyệt đơn.
     */
    @Override
    @Transactional
    public OrderResponse createOrder(UUID userId, CreateOrderRequest request) {
        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new AppException(ErrorCode.CUSTOMER_NOT_FOUND));

        ResolvedOrder resolved = resolveOrderRequest(customer, request, null);

        TransportOrder order = orderMapper.toNewOrder(request, generateUniqueOrderCode(), resolved.transportType(),
                customer, resolved.originCountry(), resolved.originCity(), resolved.destCountry(), resolved.destCity());
        for (CreateOrderHorseRequest horseRequest : request.horses()) {
            order.getOrderHorses().add(orderMapper.toOrderHorse(order, resolved.horses().get(horseRequest.horseId()), horseRequest));
        }
        return orderMapper.toOrderResponse(orderRepository.saveAndFlush(order));
    }

    /** Chỉ chủ đơn sửa được và chỉ khi còn PENDING; thứ tự kiểm tra: đơn của mình → trạng thái → toàn bộ quy tắc như lúc tạo. */
    @Override
    @Transactional
    public OrderResponse updateOrder(UUID userId, UUID orderId, CreateOrderRequest request) {
        Customer customer = findCustomerByUser(userId);
        TransportOrder order = orderRepository.findWithDetailsById(orderId)
                .filter(found -> found.getCustomer().getId().equals(customer.getId()))
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new AppException(ErrorCode.ORDER_NOT_EDITABLE);
        }

        ResolvedOrder resolved = resolveOrderRequest(customer, request, orderId);

        orderMapper.updateOrder(order, request, resolved.transportType(), resolved.originCountry(), resolved.originCity(),
                resolved.destCountry(), resolved.destCity());
        orderMapper.syncOrderHorses(order, request.horses(), resolved.horses());
        return orderMapper.toOrderResponse(orderRepository.saveAndFlush(order));
    }

    /**
     * Quyền hủy theo role được kiểm tra sau đồ thị trạng thái: từ IN_TRANSIT trở đi ai cũng nhận 409; từ READY khách hàng nhận
     * 403 còn Manager hủy được. Mọi chuyến PLANNED gắn với đơn sẽ tự động bị hủy theo để giải phóng phương tiện và thông báo.
     */
    @Override
    @Transactional
    public OrderResponse cancelOrder(UUID userId, Role role, UUID orderId, CancelOrderRequest request) {
        TransportOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));
        boolean byCustomer = role == Role.CUSTOMER;
        if (byCustomer && !order.getCustomer().getId().equals(findCustomerByUser(userId).getId())) {
            throw new AppException(ErrorCode.ORDER_NOT_FOUND);
        }
        OrderStateMachine.requireTransition(order.getStatus(), OrderStatus.CANCELLED);
        if (byCustomer && order.getStatus() == OrderStatus.READY) {
            throw new AppException(ErrorCode.ORDER_CANCEL_NOT_ALLOWED);
        }

        User actor = userRepository.getReferenceById(userId);
        Instant now = clock.instant();
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelReason(request.reason());
        order.setCancelledBy(actor);
        order.setCancelledAt(now);
        TransportOrder saved = orderRepository.saveAndFlush(order);

        cancelPlannedTrips(saved, actor, now, request.reason());
        if (!byCustomer) {
            notificationService.notify(saved.getCustomer().getUser().getId(), NotificationType.STATUS_UPDATE,
                    "Đơn " + saved.getOrderCode() + " đã bị hủy", "Lý do: " + request.reason(), saved.getId(), null);
        }
        return orderMapper.toOrderResponse(saved);
    }

    private void cancelPlannedTrips(TransportOrder order, User actor, Instant now, String reason) {
        List<Trip> plannedTrips = tripRepository.findByOrderIdAndStatus(order.getId(), TripStatus.PLANNED);
        if (plannedTrips.isEmpty()) {
            return;
        }
        String tripReason = "Đơn gốc đã bị hủy: " + reason;
        Set<UUID> recipients = new LinkedHashSet<>();
        if (order.getCoordinator() != null) {
            recipients.add(order.getCoordinator().getId());
        }
        for (Trip trip : plannedTrips) {
            trip.setStatus(TripStatus.CANCELLED);
            trip.setCancelReason(tripReason);
            trip.setCancelledBy(actor);
            trip.setCancelledAt(now);
            for (TripAssignment assignment : trip.getAssignments()) {
                recipients.add(assignment.getUser().getId());
            }
        }
        tripRepository.saveAllAndFlush(plannedTrips);
        notificationService.notifyUsers(recipients, NotificationType.STATUS_UPDATE,
                "Các chuyến của đơn " + order.getOrderCode() + " đã bị hủy", tripReason, order.getId(), null);
    }

    /** Kết quả tra cứu và kiểm tra một yêu cầu tạo/sửa đơn, để service ghi dữ liệu mà không phải tra cứu lại. */
    private record ResolvedOrder(Country originCountry, City originCity, Country destCountry, City destCity,
                                 TransportType transportType, Map<UUID, Horse> horses) {
    }

    /**
     * Mọi quy tắc dùng chung cho tạo và sửa đơn, chạy trước khi ghi dữ liệu. {@code excludeOrderId} là đơn đang sửa
     * (null khi tạo mới) để bỏ qua nó khi kiểm tra trùng lịch ngựa.
     */
    private ResolvedOrder resolveOrderRequest(Customer customer, CreateOrderRequest request, UUID excludeOrderId) {
        validateSchedule(request.requestedDeparture(), request.requestedArrival());
        validatePhotoUrls(request.horses());

        Country originCountry = findActiveCountry(request.originCountryId());
        Country destCountry = findActiveCountry(request.destCountryId());
        City originCity = findActiveCityIn(request.originCityId(), originCountry);
        City destCity = findActiveCityIn(request.destCityId(), destCountry);
        TransportType transportType = resolveTransportType(originCountry, originCity, destCountry, destCity);

        Map<UUID, Horse> horses = loadOwnedHorses(request.horses(), customer);
        ensureNoScheduleConflict(horses, request.requestedDeparture(), request.requestedArrival(), excludeOrderId);
        return new ResolvedOrder(originCountry, originCity, destCountry, destCity, transportType, horses);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> searchOrders(UUID userId, Role role, OrderStatus status,
                                                           TransportType transportType, LocalDate departureFrom,
                                                           LocalDate departureTo, String keyword, UUID customerId,
                                                           Integer page, Integer size, String sort) {
        if (departureFrom != null && departureTo != null && departureFrom.isAfter(departureTo)) {
            throw new AppException(ErrorCode.INVALID_REQUEST, "Ngày bắt đầu không được sau ngày kết thúc");
        }
        UUID ownerFilter = role == Role.CUSTOMER ? findCustomerByUser(userId).getId() : customerId;
        Pageable pageable = PageableFactory.of(page, size, sort, ALLOWED_SORT_FIELDS,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<TransportOrder> result = orderRepository.findAll(
                buildSearchSpec(status, transportType, departureFrom, departureTo, keyword, ownerFilter), pageable);
        return PageResponse.from(result, orderMapper::toOrderSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID userId, Role role, UUID orderId) {
        TransportOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));
        if (role == Role.CUSTOMER && !order.getCustomer().getId().equals(findCustomerByUser(userId).getId())) {
            throw new AppException(ErrorCode.ORDER_NOT_FOUND);
        }
        return orderMapper.toOrderResponse(order);
    }

    private Customer findCustomerByUser(UUID userId) {
        return customerRepository.findByUserId(userId)
                .orElseThrow(() -> new AppException(ErrorCode.CUSTOMER_NOT_FOUND));
    }

    private static Specification<TransportOrder> buildSearchSpec(OrderStatus status, TransportType transportType,
                                                                 LocalDate departureFrom, LocalDate departureTo,
                                                                 String keyword, UUID customerId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (customerId != null) {
                predicates.add(cb.equal(root.get("customer").get("id"), customerId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (transportType != null) {
                predicates.add(cb.equal(root.get("transportType"), transportType));
            }
            if (departureFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<Instant>get("requestedDeparture"),
                        departureFrom.atStartOfDay(ZoneOffset.UTC).toInstant()));
            }
            if (departureTo != null) {
                predicates.add(cb.lessThan(root.<Instant>get("requestedDeparture"),
                        departureTo.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()));
            }
            String cleanKeyword = InputNormalizer.blankToNull(keyword);
            if (cleanKeyword != null) {
                String pattern = SqlLike.contains(cleanKeyword);
                Join<TransportOrder, Customer> customer = root.join("customer");
                Subquery<Integer> horseMatch = query.subquery(Integer.class);
                Root<OrderHorse> orderHorse = horseMatch.from(OrderHorse.class);
                horseMatch.select(cb.literal(1)).where(
                        cb.equal(orderHorse.get("order"), root),
                        cb.or(cb.like(cb.lower(orderHorse.get("horse").get("name")), pattern, SqlLike.ESCAPE),
                                cb.like(cb.lower(orderHorse.get("horse").get("microchipNo")), pattern, SqlLike.ESCAPE)));
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("orderCode")), pattern, SqlLike.ESCAPE),
                        cb.like(cb.lower(customer.get("organizationName")), pattern, SqlLike.ESCAPE),
                        cb.exists(horseMatch)));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private void validateSchedule(Instant departure, Instant arrival) {
        if (arrival != null && !arrival.isAfter(departure)) {
            throw new AppException(ErrorCode.ORDER_INVALID_SCHEDULE, "Thời gian đến phải sau thời gian khởi hành");
        }
        int minDays = orderProperties.getMinAdvanceDays();
        Instant earliest = clock.instant().plus(minDays, ChronoUnit.DAYS);
        if (departure.isBefore(earliest)) {
            throw new AppException(ErrorCode.ORDER_INVALID_SCHEDULE,
                    "Đơn vận chuyển phải được đặt trước ít nhất " + minDays + " ngày so với thời gian khởi hành");
        }
    }

    private void validatePhotoUrls(List<CreateOrderHorseRequest> horses) {
        for (CreateOrderHorseRequest horse : horses) {
            for (String url : horse.preTransportPhotoUrls()) {
                if (!imageUrlPolicy.isValid(url)) {
                    throw new AppException(ErrorCode.ORDER_INVALID_PHOTO_URL,
                            "Ảnh minh chứng phải là ảnh đã tải lên qua API upload của hệ thống");
                }
            }
        }
    }

    private Country findActiveCountry(UUID countryId) {
        Country country = countryRepository.findById(countryId)
                .orElseThrow(() -> new AppException(ErrorCode.COUNTRY_NOT_FOUND));
        if (!country.isActive()) {
            throw new AppException(ErrorCode.COUNTRY_NOT_FOUND, "Quốc gia này hiện không còn hoạt động");
        }
        return country;
    }

    private City findActiveCityIn(UUID cityId, Country country) {
        City city = cityRepository.findById(cityId)
                .orElseThrow(() -> new AppException(ErrorCode.CITY_NOT_FOUND));
        if (!city.isActive()) {
            throw new AppException(ErrorCode.CITY_NOT_FOUND, "Thành phố này hiện không còn hoạt động");
        }
        if (!city.getCountry().getId().equals(country.getId())) {
            throw new AppException(ErrorCode.CITY_NOT_IN_COUNTRY);
        }
        return city;
    }

    /**
     * Cùng quốc gia: chỉ hợp lệ khi là nước sở tại (đơn NỘI ĐỊA). Khác quốc gia: quốc gia đến phải là nước đã hợp tác và
     * không phải nước sở tại (đơn QUỐC TẾ). Điểm đi và điểm đến không được là cùng một thành phố.
     */
    private TransportType resolveTransportType(Country originCountry, City originCity, Country destCountry, City destCity) {
        if (originCity.getId().equals(destCity.getId())) {
            throw new AppException(ErrorCode.ORDER_INVALID_ROUTE, "Điểm đi và điểm đến không được trùng nhau");
        }
        if (originCountry.getId().equals(destCountry.getId())) {
            if (!originCountry.isHomeCountry()) {
                throw new AppException(ErrorCode.ORDER_INVALID_ROUTE,
                        "Đơn vận chuyển trong cùng một quốc gia chỉ áp dụng cho nước sở tại");
            }
            return TransportType.DOMESTIC;
        }
        if (!destCountry.isPartner() || destCountry.isHomeCountry()) {
            throw new AppException(ErrorCode.COUNTRY_NOT_PARTNER);
        }
        return TransportType.INTERNATIONAL;
    }

    /** Ngựa trùng lặp trong yêu cầu là lỗi; ngựa không tồn tại hoặc của người khác đều báo HORSE_NOT_FOUND. */
    private Map<UUID, Horse> loadOwnedHorses(List<CreateOrderHorseRequest> requested, Customer customer) {
        Set<UUID> ids = new HashSet<>();
        for (CreateOrderHorseRequest horse : requested) {
            if (!ids.add(horse.horseId())) {
                throw new AppException(ErrorCode.INVALID_REQUEST, "Một con ngựa chỉ được xuất hiện một lần trong đơn");
            }
        }
        Map<UUID, Horse> horses = horseRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Horse::getId, Function.identity()));
        for (UUID id : ids) {
            Horse horse = horses.get(id);
            if (horse == null || !horse.getCustomer().getId().equals(customer.getId())) {
                throw new AppException(ErrorCode.HORSE_NOT_FOUND);
            }
        }
        return horses;
    }

    private void ensureNoScheduleConflict(Map<UUID, Horse> horses, Instant departure, Instant arrival, UUID excludeOrderId) {
        Instant end = arrival != null ? arrival : departure;
        List<UUID> conflicts = excludeOrderId == null
                ? orderHorseRepository.findHorseIdsWithOverlappingOrders(
                        horses.keySet(), OrderStateMachine.ACTIVE_STATUSES, departure, end)
                : orderHorseRepository.findHorseIdsWithOverlappingOrdersExcluding(
                        horses.keySet(), excludeOrderId, OrderStateMachine.ACTIVE_STATUSES, departure, end);
        if (!conflicts.isEmpty()) {
            String names = conflicts.stream()
                    .map(id -> horses.get(id).getName())
                    .sorted()
                    .collect(Collectors.joining(", "));
            throw new AppException(ErrorCode.ORDER_HORSE_SCHEDULE_CONFLICT,
                    "Ngựa đã nằm trong đơn vận chuyển khác trùng thời gian: " + names);
        }
    }

    private String generateUniqueOrderCode() {
        for (int attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++) {
            String code = orderCodeGenerator.next();
            if (!orderRepository.existsByOrderCode(code)) {
                return code;
            }
        }
        throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR);
    }
}
