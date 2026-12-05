package com.ledgerflow.reconciliation.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProviderStatementTransactionRepository extends JpaRepository<ProviderStatementTransaction, UUID> {
    Optional<ProviderStatementTransaction> findByProviderTransactionId(String providerTransactionId);
    boolean existsByMatchedPaymentId(UUID paymentId);
}
