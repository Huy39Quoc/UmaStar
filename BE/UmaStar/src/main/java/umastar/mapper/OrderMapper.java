package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.request.CreateOrderHorseRequest;
import umastar.dto.request.CreateOrderRequest;
import umastar.dto.response.OrderHorseResponse;
import umastar.dto.response.OrderPlaceResponse;
import umastar.dto.response.OrderResponse;
import umastar.dto.response.OrderSummaryResponse;
import umastar.dto.response.UserSummaryResponse;
import umastar.entity.City;
import umastar.entity.Country;
import umastar.entity.Customer;
import umastar.entity.Horse;
import umastar.entity.OrderHorse;
import umastar.entity.TransportOrder;
import umastar.entity.User;
import umastar.enums.TransportType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Chuyển đổi Entity ↔ DTO cho đơn vận chuyển. Mọi kiểm tra nghiệp vụ do service làm trước khi gọi vào đây. */
@Component
public class OrderMapper {

    /** Dựng đơn mới (trạng thái mặc định PENDING) cùng các dòng ngựa; {@code horseCount} lấy theo số ngựa. */
    public TransportOrder toNewOrder(CreateOrderRequest request, String orderCode, TransportType transportType,
                                     Customer customer, Country originCountry, City originCity,
                                     Country destCountry, City destCity) {
        TransportOrder order = new TransportOrder();
        order.setOrderCode(orderCode);
        order.setCustomer(customer);
        order.setOriginCountry(originCountry);
        order.setOriginCity(originCity);
        order.setOriginAddress(request.originAddress());
        order.setDestCountry(destCountry);
        order.setDestCity(destCity);
        order.setDestAddress(request.destAddress());
        order.setTransportType(transportType);
        order.setRequestedDeparture(request.requestedDeparture());
        order.setRequestedArrival(request.requestedArrival());
        order.setSpecialRequirements(request.specialRequirements());
        order.setHorseCount(request.horses().size());
        return order;
    }

    /** Ghi đè tuyến, lịch và yêu cầu đặc biệt của đơn từ yêu cầu sửa; ngựa được đồng bộ riêng bằng {@link #syncOrderHorses}. */
    public void updateOrder(TransportOrder order, CreateOrderRequest request, TransportType transportType,
                            Country originCountry, City originCity, Country destCountry, City destCity) {
        order.setOriginCountry(originCountry);
        order.setOriginCity(originCity);
        order.setOriginAddress(request.originAddress());
        order.setDestCountry(destCountry);
        order.setDestCity(destCity);
        order.setDestAddress(request.destAddress());
        order.setTransportType(transportType);
        order.setRequestedDeparture(request.requestedDeparture());
        order.setRequestedArrival(request.requestedArrival());
        order.setSpecialRequirements(request.specialRequirements());
    }

    /**
     * Đồng bộ các dòng ngựa của đơn với danh sách mới: ngựa không còn trong danh sách bị gỡ, ngựa đã có thì cập nhật ghi chú
     * và ảnh tại chỗ (không xóa rồi tạo lại để khỏi vướng ràng buộc duy nhất đơn–ngựa), ngựa mới thì thêm vào.
     */
    public void syncOrderHorses(TransportOrder order, List<CreateOrderHorseRequest> requests, Map<UUID, Horse> horses) {
        Set<UUID> wanted = requests.stream().map(CreateOrderHorseRequest::horseId).collect(Collectors.toSet());
        order.getOrderHorses().removeIf(orderHorse -> !wanted.contains(orderHorse.getHorse().getId()));
        Map<UUID, OrderHorse> existing = order.getOrderHorses().stream()
                .collect(Collectors.toMap(orderHorse -> orderHorse.getHorse().getId(), Function.identity()));
        for (CreateOrderHorseRequest request : requests) {
            OrderHorse current = existing.get(request.horseId());
            if (current == null) {
                order.getOrderHorses().add(toOrderHorse(order, horses.get(request.horseId()), request));
            } else {
                current.setPreTransportNote(request.preTransportNote());
                current.setSpecialNote(request.specialNote());
                current.getPreTransportPhotoUrls().clear();
                current.getPreTransportPhotoUrls().addAll(request.preTransportPhotoUrls());
            }
        }
        order.setHorseCount(requests.size());
    }

    public OrderHorse toOrderHorse(TransportOrder order, Horse horse, CreateOrderHorseRequest request) {
        OrderHorse orderHorse = new OrderHorse();
        orderHorse.setOrder(order);
        orderHorse.setHorse(horse);
        orderHorse.setPreTransportNote(request.preTransportNote());
        orderHorse.setSpecialNote(request.specialNote());
        orderHorse.setPreTransportPhotoUrls(new ArrayList<>(request.preTransportPhotoUrls()));
        return orderHorse;
    }

    public OrderResponse toOrderResponse(TransportOrder order) {
        return new OrderResponse(
                order.getId(),
                order.getOrderCode(),
                order.getCustomer().getId(),
                order.getCustomer().getOrganizationName(),
                order.getTransportType(),
                order.getStatus(),
                toPlace(order.getOriginCountry(), order.getOriginCity(), order.getOriginAddress()),
                toPlace(order.getDestCountry(), order.getDestCity(), order.getDestAddress()),
                order.getRequestedDeparture(),
                order.getRequestedArrival(),
                order.getHorseCount(),
                order.getSpecialRequirements(),
                order.getQuotedPrice(),
                order.getCurrency(),
                order.getRejectReason(),
                order.getCancelReason(),
                order.getApprovedAt(),
                toAssignee(order.getSpecialist()),
                toAssignee(order.getCoordinator()),
                order.getAssignedAt(),
                order.getOrderHorses().stream().map(this::toOrderHorseResponse).toList(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    public OrderSummaryResponse toOrderSummaryResponse(TransportOrder order) {
        return new OrderSummaryResponse(
                order.getId(),
                order.getOrderCode(),
                order.getCustomer().getId(),
                order.getCustomer().getOrganizationName(),
                order.getTransportType(),
                order.getStatus(),
                toPlace(order.getOriginCountry(), order.getOriginCity(), order.getOriginAddress()),
                toPlace(order.getDestCountry(), order.getDestCity(), order.getDestAddress()),
                order.getRequestedDeparture(),
                order.getRequestedArrival(),
                order.getHorseCount(),
                order.getQuotedPrice(),
                order.getCurrency(),
                order.getCreatedAt()
        );
    }

    private OrderHorseResponse toOrderHorseResponse(OrderHorse orderHorse) {
        Horse horse = orderHorse.getHorse();
        return new OrderHorseResponse(
                horse.getId(),
                horse.getName(),
                horse.getMicrochipNo(),
                orderHorse.getStallNumber(),
                orderHorse.getSpecialNote(),
                orderHorse.getPreTransportNote(),
                List.copyOf(orderHorse.getPreTransportPhotoUrls())
        );
    }

    private UserSummaryResponse toAssignee(User user) {
        return user == null ? null : new UserSummaryResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole());
    }

    private OrderPlaceResponse toPlace(Country country, City city, String address) {
        return new OrderPlaceResponse(country.getId(), country.getName(), city.getId(), city.getName(), address);
    }
}
