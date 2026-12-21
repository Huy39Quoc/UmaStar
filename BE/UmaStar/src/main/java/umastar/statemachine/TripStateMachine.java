package umastar.statemachine;

import umastar.enums.TripStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Máy trạng thái tập trung cho {@link TripStatus}: {@code PLANNED → DEPARTED → IN_TRANSIT → DELIVERED}, và chỉ chuyến
 * {@code PLANNED} mới hủy được ({@code CANCELLED}). DELIVERED và CANCELLED là trạng thái cuối. Mọi chuyển trạng thái không hợp lệ
 * đều trả 409 Conflict.
 */
public final class TripStateMachine {

    private static final Map<TripStatus, Set<TripStatus>> TRANSITIONS;

    static {
        EnumMap<TripStatus, Set<TripStatus>> map = new EnumMap<>(TripStatus.class);
        map.put(TripStatus.PLANNED, EnumSet.of(TripStatus.DEPARTED, TripStatus.CANCELLED));
        map.put(TripStatus.DEPARTED, EnumSet.of(TripStatus.IN_TRANSIT));
        map.put(TripStatus.IN_TRANSIT, EnumSet.of(TripStatus.DELIVERED));
        map.put(TripStatus.DELIVERED, EnumSet.noneOf(TripStatus.class));
        map.put(TripStatus.CANCELLED, EnumSet.noneOf(TripStatus.class));
        TRANSITIONS = Collections.unmodifiableMap(map);
    }

    private TripStateMachine() {
    }

    public static boolean canTransition(TripStatus current, TripStatus target) {
        if (current == null || target == null) {
            return false;
        }
        return TRANSITIONS.getOrDefault(current, Set.of()).contains(target);
    }

    public static void requireTransition(TripStatus current, TripStatus target) {
        if (!canTransition(current, target)) {
            throw new AppException(ErrorCode.TRIP_INVALID_STATUS_TRANSITION,
                    "Không thể chuyển chuyến từ " + current + " sang " + target);
        }
    }
}
