package umastar.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.response.OrderDocumentChecklistResponse;
import umastar.entity.Customer;
import umastar.entity.TransportOrder;
import umastar.enums.Role;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.LegalDocumentMapper;
import umastar.repository.CustomerRepository;
import umastar.repository.LegalDocumentRepository;
import umastar.repository.TransportOrderRepository;
import umastar.service.LegalDocumentService;

import java.util.UUID;

@Service
public class LegalDocumentServiceImpl implements LegalDocumentService {

    private final TransportOrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final LegalDocumentRepository legalDocumentRepository;
    private final LegalDocumentMapper legalDocumentMapper;

    public LegalDocumentServiceImpl(TransportOrderRepository orderRepository,
                                    CustomerRepository customerRepository,
                                    LegalDocumentRepository legalDocumentRepository,
                                    LegalDocumentMapper legalDocumentMapper) {
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.legalDocumentRepository = legalDocumentRepository;
        this.legalDocumentMapper = legalDocumentMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public OrderDocumentChecklistResponse getOrderDocuments(UUID userId, Role role, UUID orderId) {
        TransportOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));
        if (role == Role.CUSTOMER) {
            Customer customer = customerRepository.findByUserId(userId)
                    .orElseThrow(() -> new AppException(ErrorCode.CUSTOMER_NOT_FOUND));
            if (!order.getCustomer().getId().equals(customer.getId())) {
                throw new AppException(ErrorCode.ORDER_NOT_FOUND);
            }
        }
        return legalDocumentMapper.toChecklist(order, legalDocumentRepository.findByOrderId(orderId));
    }
}
