package umastar.statemachine;

import umastar.enums.OrderStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Máy trạng thái tập trung cho {@link OrderStatus}; mọi chuyển trạng thái không hợp lệ đều trả 409 Conflict. */
public final class OrderStateMachine {

    /** Các trạng thái đơn còn đang hoạt động (chặn trùng lịch ngựa và xóa ngựa). */
    public static final Set<OrderStatus> ACTIVE_STATUSES = Collections.unmodifiableSet(
            EnumSet.complementOf(EnumSet.of(OrderStatus.REJECTED, OrderStatus.COMPLETED, OrderStatus.CANCELLED)));

    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS;

    static {
        EnumMap<OrderStatus, Set<OrderStatus>> map = new EnumMap<>(OrderStatus.class);
        map.put(OrderStatus.PENDING, EnumSet.of(
                OrderStatus.APPROVED, OrderStatus.DOC_PROCESSING, OrderStatus.READY,
                OrderStatus.REJECTED, OrderStatus.CANCELLED));
        map.put(OrderStatus.APPROVED, EnumSet.of(
                OrderStatus.DOC_PROCESSING, OrderStatus.READY, OrderStatus.CANCELLED));
        map.put(OrderStatus.DOC_PROCESSING, EnumSet.of(OrderStatus.READY, OrderStatus.CANCELLED));
        map.put(OrderStatus.READY, EnumSet.of(
                OrderStatus.DOC_PROCESSING, OrderStatus.IN_TRANSIT, OrderStatus.CANCELLED));
        map.put(OrderStatus.IN_TRANSIT, EnumSet.of(OrderStatus.DELIVERED));
        map.put(OrderStatus.DELIVERED, EnumSet.of(OrderStatus.COMPLETED));
        map.put(OrderStatus.REJECTED, EnumSet.noneOf(OrderStatus.class));
        map.put(OrderStatus.COMPLETED, EnumSet.noneOf(OrderStatus.class));
        map.put(OrderStatus.CANCELLED, EnumSet.noneOf(OrderStatus.class));
        TRANSITIONS = Collections.unmodifiableMap(map);
    }

    private OrderStateMachine() {
    }

    public static boolean canTransition(OrderStatus current, OrderStatus target) {
        if (current == null || target == null) {
            return false;
        }
        return TRANSITIONS.getOrDefault(current, Set.of()).contains(target);
    }

    public static void requireTransition(OrderStatus current, OrderStatus target) {
        if (!canTransition(current, target)) {
            throw new AppException(ErrorCode.ORDER_INVALID_STATUS_TRANSITION,
                    "Không thể chuyển đơn vận chuyển từ " + current + " sang " + target);
        }
    }
}

