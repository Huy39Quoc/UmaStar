package umastar.statemachine;

import org.junit.jupiter.api.Test;
import umastar.enums.TripStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TripStateMachineTest {

    @Test
    void allowsExpectedTripLifecycleTransitions() {
        assertTrue(TripStateMachine.canTransition(TripStatus.PLANNED, TripStatus.DEPARTED));
        assertTrue(TripStateMachine.canTransition(TripStatus.PLANNED, TripStatus.CANCELLED));
        assertTrue(TripStateMachine.canTransition(TripStatus.DEPARTED, TripStatus.IN_TRANSIT));
        assertTrue(TripStateMachine.canTransition(TripStatus.IN_TRANSIT, TripStatus.DELIVERED));
    }

    @Test
    void rejectsInvalidAndTerminalTransitions() {
        assertFalse(TripStateMachine.canTransition(null, TripStatus.DEPARTED));
        assertFalse(TripStateMachine.canTransition(TripStatus.PLANNED, null));
        assertFalse(TripStateMachine.canTransition(TripStatus.PLANNED, TripStatus.IN_TRANSIT));
        assertFalse(TripStateMachine.canTransition(TripStatus.DEPARTED, TripStatus.CANCELLED));
        assertFalse(TripStateMachine.canTransition(TripStatus.DELIVERED, TripStatus.PLANNED));
        assertFalse(TripStateMachine.canTransition(TripStatus.CANCELLED, TripStatus.PLANNED));

        AppException ex = assertThrows(AppException.class,
                () -> TripStateMachine.requireTransition(TripStatus.PLANNED, TripStatus.DELIVERED));
        assertEquals(ErrorCode.TRIP_INVALID_STATUS_TRANSITION, ex.getErrorCode());
    }
}

