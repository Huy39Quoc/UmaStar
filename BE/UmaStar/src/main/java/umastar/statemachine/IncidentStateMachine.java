package umastar.statemachine;

import umastar.enums.IncidentStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Máy trạng thái tập trung cho {@link IncidentStatus}: {@code OPEN → HANDLING → RESOLVED}. Không được bỏ bước (OPEN không đóng
 * thẳng sang RESOLVED) và RESOLVED là trạng thái cuối. Mọi chuyển trạng thái không hợp lệ đều trả 409 Conflict.
 */
public final class IncidentStateMachine {

    private static final Map<IncidentStatus, Set<IncidentStatus>> TRANSITIONS;

    static {
        EnumMap<IncidentStatus, Set<IncidentStatus>> map = new EnumMap<>(IncidentStatus.class);
        map.put(IncidentStatus.OPEN, EnumSet.of(IncidentStatus.HANDLING));
        map.put(IncidentStatus.HANDLING, EnumSet.of(IncidentStatus.RESOLVED));
        map.put(IncidentStatus.RESOLVED, EnumSet.noneOf(IncidentStatus.class));
        TRANSITIONS = Collections.unmodifiableMap(map);
    }

    private IncidentStateMachine() {
    }

    public static boolean canTransition(IncidentStatus current, IncidentStatus target) {
        if (current == null || target == null) {
            return false;
        }
        return TRANSITIONS.getOrDefault(current, Set.of()).contains(target);
    }

    public static void requireTransition(IncidentStatus current, IncidentStatus target) {
        if (!canTransition(current, target)) {
            throw new AppException(ErrorCode.INCIDENT_INVALID_STATUS_TRANSITION,
                    "Không thể chuyển sự cố từ " + current + " sang " + target);
        }
    }
}
