package com.fintech.ledgerflow.payments.domain;

import com.fintech.ledgerflow.payments.application.IllegalPaymentTransitionException;
import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "payments")
public class Payments {

    @Id
    private UUID id;
    private String merchantReference;
    private String phoneNumber;
    private long amount;
    @Enumerated(EnumType.STRING)
    private PaymentStatus status;
    @Version
    private long version;

    protected Payments() {}

    public Payments(UUID id, String merchantReference, String phoneNumber, long amount, PaymentStatus status) {
        this.id = id;
        this.merchantReference = merchantReference;
        this.phoneNumber = phoneNumber;
        this.amount = amount;
        this.status = status;
    }

    private void markPending(){transitionTo(PaymentStatus.PENDING);}

    public void transitionTo(PaymentStatus target){
        boolean allowed = (status == PaymentStatus.INITIATED && target == PaymentStatus.PENDING )
                || (status == PaymentStatus.PENDING && target == PaymentStatus.SUCCEEDED)
                || target == PaymentStatus.FAILED
                || target == PaymentStatus.TIMED_OUT;

        if (!allowed){
            throw new IllegalPaymentTransitionException(" %s Payment cannot transition from %s to %s"
                    .formatted(id, status , target));
        }
        status = target;
    }

    public UUID getId() {
        return id;
    }
    public String getStatus() {
        return status.name();
    }

}
