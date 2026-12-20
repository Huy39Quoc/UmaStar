package umastar.statemachine;

import org.junit.jupiter.api.Test;
import umastar.enums.IncidentStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IncidentStateMachineTest {

    @Test
    void allowsLinearOpenToHandlingToResolved() {
        assertTrue(IncidentStateMachine.canTransition(IncidentStatus.OPEN, IncidentStatus.HANDLING));
        assertTrue(IncidentStateMachine.canTransition(IncidentStatus.HANDLING, IncidentStatus.RESOLVED));
    }

    @Test
    void rejectsSkippingRevertingAndNullStates() {
        assertFalse(IncidentStateMachine.canTransition(IncidentStatus.OPEN, IncidentStatus.RESOLVED));
        assertFalse(IncidentStateMachine.canTransition(IncidentStatus.HANDLING, IncidentStatus.OPEN));
        assertFalse(IncidentStateMachine.canTransition(IncidentStatus.RESOLVED, IncidentStatus.HANDLING));
        assertFalse(IncidentStateMachine.canTransition(null, IncidentStatus.HANDLING));

        AppException ex = assertThrows(AppException.class,
                () -> IncidentStateMachine.requireTransition(IncidentStatus.OPEN, IncidentStatus.RESOLVED));
        assertEquals(ErrorCode.INCIDENT_INVALID_STATUS_TRANSITION, ex.getErrorCode());
    }
}

