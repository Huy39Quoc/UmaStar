package umastar.statemachine;

import org.junit.jupiter.api.Test;
import umastar.enums.ApprovalStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApprovalStateMachineTest {

    @Test
    void allowsValidDocumentReviewFlowIncludingResubmissionAfterRejection() {
        assertTrue(ApprovalStateMachine.canTransition(ApprovalStatus.MISSING, ApprovalStatus.SUBMITTED));
        assertTrue(ApprovalStateMachine.canTransition(ApprovalStatus.SUBMITTED, ApprovalStatus.UNDER_REVIEW));
        assertTrue(ApprovalStateMachine.canTransition(ApprovalStatus.UNDER_REVIEW, ApprovalStatus.APPROVED));
        assertTrue(ApprovalStateMachine.canTransition(ApprovalStatus.UNDER_REVIEW, ApprovalStatus.REJECTED));
        assertTrue(ApprovalStateMachine.canTransition(ApprovalStatus.REJECTED, ApprovalStatus.SUBMITTED));
    }

    @Test
    void rejectsSkippedTerminalAndNullTransitions() {
        assertFalse(ApprovalStateMachine.canTransition(null, ApprovalStatus.SUBMITTED));
        assertFalse(ApprovalStateMachine.canTransition(ApprovalStatus.MISSING, null));
        assertFalse(ApprovalStateMachine.canTransition(ApprovalStatus.MISSING, ApprovalStatus.APPROVED));
        assertFalse(ApprovalStateMachine.canTransition(ApprovalStatus.SUBMITTED, ApprovalStatus.APPROVED));
        assertFalse(ApprovalStateMachine.canTransition(ApprovalStatus.APPROVED, ApprovalStatus.REJECTED));
        assertFalse(ApprovalStateMachine.canTransition(ApprovalStatus.APPROVED, ApprovalStatus.SUBMITTED));

        AppException ex = assertThrows(AppException.class,
                () -> ApprovalStateMachine.requireTransition(ApprovalStatus.SUBMITTED, ApprovalStatus.APPROVED));
        assertEquals(ErrorCode.DOCUMENT_INVALID_STATUS_TRANSITION, ex.getErrorCode());
    }
}

