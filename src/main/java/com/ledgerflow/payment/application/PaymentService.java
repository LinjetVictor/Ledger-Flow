package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.Payment;
import com.ledgerflow.payment.domain.PaymentRepository;
import java.util.UUID;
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

    @Transactional(readOnly = true)
    public Payment get(UUID paymentId) {
        return payments.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException("Payment %s does not exist".formatted(paymentId)));
    }
}
