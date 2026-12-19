package umastar.statemachine;

import umastar.enums.ApprovalStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Máy trạng thái tập trung cho {@link ApprovalStatus} của giấy tờ pháp lý; mọi chuyển trạng thái không hợp lệ đều trả 409 Conflict.
 * <pre>
 * MISSING ──► SUBMITTED ──► UNDER_REVIEW ──► APPROVED
 *                 ▲               │
 *                 └── REJECTED ◄──┘
 * </pre>
 * {@code REJECTED → SUBMITTED} cho phép tải giấy tờ khác lên sau khi bị từ chối (nếu không giấy tờ sẽ kẹt vĩnh viễn);
 * {@code APPROVED} là trạng thái cuối. Không được bỏ bước: ví dụ không thể duyệt giấy tờ chưa qua nộp cơ quan chức năng.
 */
public final class ApprovalStateMachine {

    private static final Map<ApprovalStatus, Set<ApprovalStatus>> TRANSITIONS;

    static {
        EnumMap<ApprovalStatus, Set<ApprovalStatus>> map = new EnumMap<>(ApprovalStatus.class);
        map.put(ApprovalStatus.MISSING, EnumSet.of(ApprovalStatus.SUBMITTED));
        map.put(ApprovalStatus.SUBMITTED, EnumSet.of(ApprovalStatus.UNDER_REVIEW));
        map.put(ApprovalStatus.UNDER_REVIEW, EnumSet.of(ApprovalStatus.APPROVED, ApprovalStatus.REJECTED));
        map.put(ApprovalStatus.REJECTED, EnumSet.of(ApprovalStatus.SUBMITTED));
        map.put(ApprovalStatus.APPROVED, EnumSet.noneOf(ApprovalStatus.class));
        TRANSITIONS = Collections.unmodifiableMap(map);
    }

    private ApprovalStateMachine() {
    }

    public static boolean canTransition(ApprovalStatus current, ApprovalStatus target) {
        if (current == null || target == null) {
            return false;
        }
        return TRANSITIONS.getOrDefault(current, Set.of()).contains(target);
    }

    public static void requireTransition(ApprovalStatus current, ApprovalStatus target) {
        if (!canTransition(current, target)) {
            throw new AppException(ErrorCode.DOCUMENT_INVALID_STATUS_TRANSITION,
                    "Không thể chuyển giấy tờ từ trạng thái " + current + " sang " + target);
        }
    }
}
