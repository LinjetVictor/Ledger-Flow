package com.ledgerflow.payment.api;

import com.ledgerflow.payment.domain.Payment;
import com.ledgerflow.payment.domain.PaymentStatus;
import java.util.UUID;

public record PaymentResponse(UUID id, PaymentStatus status, long amountMinor) {
    static PaymentResponse from(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getStatus(), payment.getAmountMinor());
    }
}
