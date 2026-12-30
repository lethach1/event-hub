package com.eventhub.registration.service;

import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.registration.entity.RegistrationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RegistrationStateMachineTest {

    private RegistrationStateMachine stateMachine;

    @BeforeEach
    void setUp() {
        stateMachine = new RegistrationStateMachine();
    }

    @Test
    void allowsPendingPaymentToConfirmed() {
        assertDoesNotThrow(() -> stateMachine.assertTransition(
                RegistrationStatus.PENDING_PAYMENT, RegistrationStatus.CONFIRMED));
    }

    @Test
    void allowsClosingCheckedInTicketsWhenEventIsCancelled() {
        assertDoesNotThrow(() -> stateMachine.assertTransition(
                RegistrationStatus.CHECKED_IN, RegistrationStatus.REFUND_PENDING));
        assertDoesNotThrow(() -> stateMachine.assertTransition(
                RegistrationStatus.CHECKED_IN, RegistrationStatus.CANCELLED));
    }

    @Test
    void rejectsCheckedInToConfirmed() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> stateMachine.assertTransition(
                        RegistrationStatus.CHECKED_IN, RegistrationStatus.CONFIRMED));
        assertEquals(MsgCode.REGISTRATION_INVALID_STATE, ex.getMsgCode());
    }
}
