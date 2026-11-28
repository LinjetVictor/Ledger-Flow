package com.fintech.ledgerflow.payments.application;

import com.fintech.ledgerflow.payments.domain.PaymentRepository;
import com.fintech.ledgerflow.payments.domain.Payments;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class PaymentService {
    private final PaymentRepository payments;

    public PaymentService(PaymentRepository payments) {
        this.payments = payments;
    }

    public UUID initiate(String merchantReference, String phoneNumber, long amount) {
        Payments payment = new Payments(UUID.randomUUID(), merchantReference, phoneNumber, amount);
        payments.markPending();
        return payments.save(payment).getId();
    }

}
