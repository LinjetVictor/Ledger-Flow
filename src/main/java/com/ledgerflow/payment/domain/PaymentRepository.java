package com.ledgerflow.payment.domain;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select payment from Payment payment where payment.id = :id")
    Optional<Payment> findByIdForUpdate(UUID id);

    List<Payment> findByStatusAndCreatedAtBefore(PaymentStatus status, Instant before);

    @Query("""
            select payment from Payment payment
            where payment.status = com.ledgerflow.payment.domain.PaymentStatus.SUCCEEDED
              and payment.amountMinor = :amountMinor
              and payment.phoneNumber = :phoneNumber
              and payment.createdAt between :from and :to
            """)
    List<Payment> findSucceededByAmountPhoneAndCreatedAtBetween(long amountMinor, String phoneNumber, Instant from, Instant to);

    @Query("""
            select payment from Payment payment
            where payment.status = com.ledgerflow.payment.domain.PaymentStatus.SUCCEEDED
              and payment.phoneNumber = :phoneNumber
              and payment.createdAt between :from and :to
            """)
    List<Payment> findSucceededByPhoneAndCreatedAtBetween(String phoneNumber, Instant from, Instant to);
}

