package com.fintech.ledgerflow.payment.application;


import java.util.UUID;

import com.fintech.ledgerflow.payment.domain.Payment;
import com.fintech.ledgerflow.payment.domain.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private final PaymentRepository payments;

    public PaymentService(PaymentRepository payments) {
        this.payments = payments;
    }

    @Transactional
    public UUID initiate(String merchantReference, long amountMinor, String phoneNumber) {
        Payment payment = new Payment(UUID.randomUUID(), merchantReference, amountMinor, phoneNumber);
        payment.markPending();
        return payments.save(payment).getId();
    }
}
