package umastar.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.request.UpdateFinalCostRequest;
import umastar.dto.response.FinalCostResponse;
import umastar.entity.TransportOrder;
import umastar.enums.OrderStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.HandoverMapper;
import umastar.repository.TransportOrderRepository;
import umastar.service.OrderFinalCostService;

import java.util.UUID;

@Service
public class OrderFinalCostServiceImpl implements OrderFinalCostService {

    private final TransportOrderRepository orderRepository;
    private final HandoverMapper mapper;

    public OrderFinalCostServiceImpl(TransportOrderRepository orderRepository, HandoverMapper mapper) {
        this.orderRepository = orderRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public FinalCostResponse updateFinalCost(UUID orderId, UpdateFinalCostRequest request) {
        TransportOrder order = orderRepository.findById(orderId).orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));
        if (order.getStatus() != OrderStatus.DELIVERED && order.getStatus() != OrderStatus.COMPLETED) {
            throw new AppException(ErrorCode.ORDER_FINAL_COST_NOT_ALLOWED,
                    "Đơn đang ở trạng thái " + order.getStatus() + ", chỉ chốt chi phí khi đơn đã giao (DELIVERED) hoặc hoàn tất (COMPLETED)");
        }
        order.setActualCost(request.actualCost());
        return mapper.toFinalCostResponse(orderRepository.saveAndFlush(order));
    }
}
