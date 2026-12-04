package com.ledgerflow.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ledgerflow.payment.application.IllegalPaymentTransitionException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentTest {

    @Test
    void allowsPendingToSucceeded() {
        Payment payment = new Payment(UUID.randomUUID(), "order-1", 1_500, "254700000000");

        payment.markPending();
        payment.transitionTo(PaymentStatus.SUCCEEDED);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
    }

    @Test
    void rejectsSuccessBeforePending() {
        Payment payment = new Payment(UUID.randomUUID(), "order-1", 1_500, "254700000000");

        assertThatThrownBy(() -> payment.transitionTo(PaymentStatus.SUCCEEDED))
                .isInstanceOf(IllegalPaymentTransitionException.class)
                .hasMessageContaining("INITIATED");
    }

    @Test
    void rejectsTerminalStateOverwrite() {
        Payment payment = new Payment(UUID.randomUUID(), "order-1", 1_500, "254700000000");
        payment.markPending();
        payment.transitionTo(PaymentStatus.FAILED);

        assertThatThrownBy(() -> payment.transitionTo(PaymentStatus.SUCCEEDED))
                .isInstanceOf(IllegalPaymentTransitionException.class)
                .hasMessageContaining("FAILED");
    }
}
