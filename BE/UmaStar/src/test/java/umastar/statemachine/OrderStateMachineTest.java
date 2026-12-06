package umastar.statemachine;

import org.junit.jupiter.api.Test;
import umastar.enums.OrderStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderStateMachineTest {

    @Test
    void allowsExpectedOrderLifecycleTransitions() {
        assertTrue(OrderStateMachine.canTransition(OrderStatus.PENDING, OrderStatus.DOC_PROCESSING));
        assertTrue(OrderStateMachine.canTransition(OrderStatus.PENDING, OrderStatus.READY));
        assertTrue(OrderStateMachine.canTransition(OrderStatus.PENDING, OrderStatus.REJECTED));
        assertTrue(OrderStateMachine.canTransition(OrderStatus.PENDING, OrderStatus.CANCELLED));
        assertTrue(OrderStateMachine.canTransition(OrderStatus.DOC_PROCESSING, OrderStatus.READY));
        assertTrue(OrderStateMachine.canTransition(OrderStatus.READY, OrderStatus.DOC_PROCESSING));
        assertTrue(OrderStateMachine.canTransition(OrderStatus.READY, OrderStatus.IN_TRANSIT));
        assertTrue(OrderStateMachine.canTransition(OrderStatus.IN_TRANSIT, OrderStatus.DELIVERED));
        assertTrue(OrderStateMachine.canTransition(OrderStatus.DELIVERED, OrderStatus.COMPLETED));
    }

    @Test
    void rejectsInvalidAndTerminalTransitions() {
        assertFalse(OrderStateMachine.canTransition(null, OrderStatus.APPROVED));
        assertFalse(OrderStateMachine.canTransition(OrderStatus.PENDING, null));
        assertFalse(OrderStateMachine.canTransition(OrderStatus.PENDING, OrderStatus.COMPLETED));
        assertFalse(OrderStateMachine.canTransition(OrderStatus.IN_TRANSIT, OrderStatus.CANCELLED));
        assertFalse(OrderStateMachine.canTransition(OrderStatus.COMPLETED, OrderStatus.CANCELLED));
        assertFalse(OrderStateMachine.canTransition(OrderStatus.REJECTED, OrderStatus.PENDING));

        AppException ex = assertThrows(AppException.class,
                () -> OrderStateMachine.requireTransition(OrderStatus.IN_TRANSIT, OrderStatus.CANCELLED));
        assertEquals(ErrorCode.ORDER_INVALID_STATUS_TRANSITION, ex.getErrorCode());
    }
}

