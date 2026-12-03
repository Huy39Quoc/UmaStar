package umastar.service.impl;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.request.CreateHorseRequest;
import umastar.dto.request.UpdateHorseRequest;
import umastar.dto.response.HorseResponse;
import umastar.dto.response.PageResponse;
import umastar.entity.Customer;
import umastar.entity.Horse;
import umastar.enums.HorseSex;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.HorseMapper;
import umastar.repository.CustomerRepository;
import umastar.repository.HorseRepository;
import umastar.repository.OrderHorseRepository;
import umastar.service.HorseService;
import umastar.util.InputNormalizer;
import umastar.util.PageableFactory;
import umastar.util.SqlLike;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class HorseServiceImpl implements HorseService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("name", "birthDate", "createdAt");

    /** Đơn chưa kết thúc: mọi trạng thái trừ bị từ chối, đã hoàn tất và đã hủy. */
    static final Set<OrderStatus> ACTIVE_ORDER_STATUSES = EnumSet.complementOf(
            EnumSet.of(OrderStatus.REJECTED, OrderStatus.COMPLETED, OrderStatus.CANCELLED));

    private final HorseRepository horseRepository;
    private final CustomerRepository customerRepository;
    private final OrderHorseRepository orderHorseRepository;
    private final HorseMapper horseMapper;

    public HorseServiceImpl(HorseRepository horseRepository,
                            CustomerRepository customerRepository,
                            OrderHorseRepository orderHorseRepository,
                            HorseMapper horseMapper) {
        this.horseRepository = horseRepository;
        this.customerRepository = customerRepository;
        this.orderHorseRepository = orderHorseRepository;
        this.horseMapper = horseMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<HorseResponse> searchHorses(UUID userId, Role role, String keyword, HorseSex sex, UUID customerId,
                                                    Integer page, Integer size, String sort) {
        UUID ownerFilter = role == Role.CUSTOMER ? findCustomerOrThrow(userId).getId() : customerId;
        Pageable pageable = PageableFactory.of(
                page, size, sort, ALLOWED_SORT_FIELDS, Sort.by(Sort.Direction.ASC, "name"));
        Page<Horse> result = horseRepository.findAll(buildSearchSpec(keyword, sex, ownerFilter), pageable);
        return PageResponse.from(result, horseMapper::toHorseResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public HorseResponse getHorse(UUID userId, Role role, UUID horseId) {
        Horse horse = findHorseOrThrow(horseId);
        if (role == Role.CUSTOMER) {
            requireOwnedBy(horse, findCustomerOrThrow(userId));
        }
        return horseMapper.toHorseResponse(horse);
    }

    /**
     * Hai yêu cầu đăng ký cùng số microchip chạy song song: ràng buộc {@code uk_horses_microchip_no} của DB sẽ chặn và
     * {@code GlobalExceptionHandler} đổi thành MICROCHIP_ALREADY_EXISTS.
     */
    @Override
    @Transactional
    public HorseResponse createHorse(UUID userId, CreateHorseRequest request) {
        Customer owner = findCustomerOrThrow(userId);
        if (horseRepository.existsByMicrochipNo(request.microchipNo())) {
            throw new AppException(ErrorCode.MICROCHIP_ALREADY_EXISTS);
        }
        Horse saved = horseRepository.saveAndFlush(horseMapper.toNewHorse(request, owner));
        return horseMapper.toHorseResponse(saved);
    }

    /** Mọi kiểm tra chạy TRƯỚC khi gán dữ liệu, nên khi báo lỗi thì ngựa không bị đổi dở. */
    @Override
    @Transactional
    public HorseResponse updateHorse(UUID userId, UUID horseId, UpdateHorseRequest request) {
        Horse horse = findHorseOrThrow(horseId);
        requireOwnedBy(horse, findCustomerOrThrow(userId));
        if (horseRepository.existsByMicrochipNoAndIdNot(request.microchipNo(), horseId)) {
            throw new AppException(ErrorCode.MICROCHIP_ALREADY_EXISTS);
        }
        horseMapper.updateHorse(horse, request);
        return horseMapper.toHorseResponse(horseRepository.saveAndFlush(horse));
    }

    @Override
    @Transactional
    public void deleteHorse(UUID userId, UUID horseId) {
        Horse horse = findHorseOrThrow(horseId);
        requireOwnedBy(horse, findCustomerOrThrow(userId));
        if (orderHorseRepository.existsByHorseIdAndOrderStatusIn(horseId, ACTIVE_ORDER_STATUSES)) {
            throw new AppException(ErrorCode.HORSE_IN_ACTIVE_ORDER);
        }
        if (orderHorseRepository.existsByHorseId(horseId)) {
            throw new AppException(ErrorCode.RESOURCE_IN_USE,
                    "Ngựa đã từng tham gia đơn vận chuyển nên không thể xóa để giữ lịch sử vận chuyển");
        }
        horseRepository.delete(horse);
        horseRepository.flush();
    }

    private Customer findCustomerOrThrow(UUID userId) {
        return customerRepository.findByUserId(userId)
                .orElseThrow(() -> new AppException(ErrorCode.CUSTOMER_NOT_FOUND));
    }

    private Horse findHorseOrThrow(UUID horseId) {
        return horseRepository.findWithCustomerById(horseId)
                .orElseThrow(() -> new AppException(ErrorCode.HORSE_NOT_FOUND));
    }

    /** Ngựa của người khác báo y hệt "không tìm thấy" để không lộ việc ngựa đó có tồn tại. */
    private static void requireOwnedBy(Horse horse, Customer customer) {
        if (!horse.getCustomer().getId().equals(customer.getId())) {
            throw new AppException(ErrorCode.HORSE_NOT_FOUND);
        }
    }

    private static Specification<Horse> buildSearchSpec(String keyword, HorseSex sex, UUID customerId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (customerId != null) {
                predicates.add(cb.equal(root.get("customer").get("id"), customerId));
            }
            if (sex != null) {
                predicates.add(cb.equal(root.get("sex"), sex));
            }
            String cleanKeyword = InputNormalizer.blankToNull(keyword);
            if (cleanKeyword != null) {
                String pattern = SqlLike.contains(cleanKeyword);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern, SqlLike.ESCAPE),
                        cb.like(cb.lower(root.get("microchipNo")), pattern, SqlLike.ESCAPE),
                        cb.like(cb.lower(root.get("passportNo")), pattern, SqlLike.ESCAPE),
                        cb.like(cb.lower(root.get("breed")), pattern, SqlLike.ESCAPE)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
