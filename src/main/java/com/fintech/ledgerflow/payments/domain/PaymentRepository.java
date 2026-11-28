package com.fintech.ledgerflow.payments.domain;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;


public interface PaymentRepository extends JpaRepository<Payments, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT payment FROM Payments payment WHERE payment.id = :id")
    Payments findByIdForUpdate(UUID id);
}
