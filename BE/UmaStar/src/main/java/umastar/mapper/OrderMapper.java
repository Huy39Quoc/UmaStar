package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.request.CreateOrderHorseRequest;
import umastar.dto.request.CreateOrderRequest;
import umastar.dto.response.OrderHorseResponse;
import umastar.dto.response.OrderPlaceResponse;
import umastar.dto.response.OrderResponse;
import umastar.dto.response.OrderSummaryResponse;
import umastar.entity.City;
import umastar.entity.Country;
import umastar.entity.Customer;
import umastar.entity.Horse;
import umastar.entity.OrderHorse;
import umastar.entity.TransportOrder;
import umastar.enums.TransportType;

import java.util.ArrayList;
import java.util.List;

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

    private OrderPlaceResponse toPlace(Country country, City city, String address) {
        return new OrderPlaceResponse(country.getId(), country.getName(), city.getId(), city.getName(), address);
    }
}
