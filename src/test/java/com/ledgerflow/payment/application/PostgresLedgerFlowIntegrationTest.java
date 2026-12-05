package com.ledgerflow.payment.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ledgerflow.ledger.domain.Account;
import com.ledgerflow.ledger.domain.AccountRepository;
import com.ledgerflow.ledger.domain.JournalEntry;
import com.ledgerflow.ledger.domain.JournalEntryRepository;
import com.ledgerflow.ledger.domain.Posting;
import com.ledgerflow.ledger.domain.PostingRepository;
import com.ledgerflow.payment.domain.OutboxEvent;
import com.ledgerflow.payment.domain.OutboxEventRepository;
import com.ledgerflow.payment.domain.PaymentRepository;
import com.ledgerflow.payment.domain.PaymentStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest(properties = {
        "payment.recovery.enabled=false",
        "outbox.publisher.enabled=false",
        "reconciliation.missing-provider-enabled=false"
})
@Testcontainers(disabledWithoutDocker = true)
class PostgresLedgerFlowIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("ledgerflow")
            .withUsername("ledgerflow")
            .withPassword("ledgerflow");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired private JdbcTemplate jdbc;
    @Autowired private AccountRepository accounts;
    @Autowired private JournalEntryRepository journalEntries;
    @Autowired private PostingRepository postings;
    @Autowired private PaymentRepository payments;
    @Autowired private PaymentService paymentService;
    @Autowired private ProviderCallbackService callbacks;
    @Autowired private OutboxEventRepository outbox;
    @Autowired private OutboxClaimService claims;
    @Autowired private TransactionTemplate transactions;

    @BeforeEach
    void resetDatabase() {
        jdbc.execute("TRUNCATE TABLE outbox_events, provider_callback_inbox, payment_recovery_attempts, reconciliation_breaks, provider_statement_transactions, postings, journal_entries, payments, accounts CASCADE");
        accounts.saveAll(List.of(
                new Account(UUID.randomUUID(), "MPESA_CLEARING", "M-Pesa clearing"),
                new Account(UUID.randomUUID(), "CUSTOMER_RECEIPTS", "Customer receipts")));
    }

    @Test
    void duplicateSuccessCallbackSettlesExactlyOnce() {
        UUID paymentId = paymentService.initiate("order-" + UUID.randomUUID(), 1_500, "254700000000");
        ProviderCallbackCommand callback = new ProviderCallbackCommand("MPE-" + UUID.randomUUID(), paymentId, PaymentStatus.SUCCEEDED, "{}");

        assertThat(callbacks.receive(callback)).isEqualTo(ProviderCallbackService.CallbackOutcome.APPLIED);
        assertThat(callbacks.receive(callback)).isEqualTo(ProviderCallbackService.CallbackOutcome.DUPLICATE);

        assertThat(payments.findById(paymentId)).hasValueSatisfying(payment -> assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCEEDED));
        assertThat(journalEntries.count()).isEqualTo(1);
        assertThat(postings.count()).isEqualTo(2);
        assertThat(outbox.count()).isEqualTo(1);
    }

    @Test
    void databaseRejectsUnbalancedJournalEntryAtCommit() {
        UUID accountId = accounts.findByCode("MPESA_CLEARING").orElseThrow().getId();

        assertThatThrownBy(() -> transactions.executeWithoutResult(status -> {
            UUID entryId = UUID.randomUUID();
            journalEntries.save(new JournalEntry(entryId, "unbalanced-" + UUID.randomUUID(), "Invalid entry"));
            postings.save(new Posting(UUID.randomUUID(), entryId, accountId, 500));
        })).isInstanceOf(RuntimeException.class);

        assertThat(journalEntries.count()).isZero();
    }

    @Test
    void competingOutboxClaimsDoNotReceiveTheSameEvent() {
        outbox.save(new OutboxEvent(UUID.randomUUID(), "PAYMENT", UUID.randomUUID(), "payment.succeeded", "{}"));
        Instant now = Instant.parse("2026-12-05T12:00:00Z");

        List<OutboxEvent> firstWorker = claims.claim("worker-one", now, now.plusSeconds(60), 10);
        List<OutboxEvent> secondWorker = claims.claim("worker-two", now, now.plusSeconds(60), 10);

        assertThat(firstWorker).hasSize(1);
        assertThat(secondWorker).isEmpty();
    }
}
