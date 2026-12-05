package com.ledgerflow.reconciliation.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReconciliationBreakRepository extends JpaRepository<ReconciliationBreak, UUID> {
    Optional<ReconciliationBreak> findByBreakKey(String breakKey);
}
