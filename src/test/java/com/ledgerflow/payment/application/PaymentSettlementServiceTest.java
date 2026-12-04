package com.ledgerflow.payment.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ledgerflow.ledger.application.CreateJournalEntryCommand;
import com.ledgerflow.ledger.application.LedgerService;
import com.ledgerflow.ledger.domain.Account;
import com.ledgerflow.ledger.domain.AccountRepository;
import com.ledgerflow.payment.domain.Payment;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentSettlementServiceTest {
    @Mock
    private LedgerService ledger;
    @Mock
    private AccountRepository accounts;

    @Test
    void postsBalancedEntryUsingProviderTransactionAsIdempotencyKey() {
        UUID clearingId = UUID.randomUUID();
        UUID receiptsId = UUID.randomUUID();
        Payment payment = new Payment(UUID.randomUUID(), "order-1", 1_500, "254700000000");
        when(accounts.findByCode("MPESA_CLEARING")).thenReturn(Optional.of(new Account(clearingId, "MPESA_CLEARING", "M-Pesa clearing")));
        when(accounts.findByCode("CUSTOMER_RECEIPTS")).thenReturn(Optional.of(new Account(receiptsId, "CUSTOMER_RECEIPTS", "Customer receipts")));
        PaymentSettlementService service = new PaymentSettlementService(ledger, accounts,
                new SettlementAccountProperties("MPESA_CLEARING", "CUSTOMER_RECEIPTS"));

        service.settleSucceededPayment(payment, "MPE-123");

        ArgumentCaptor<CreateJournalEntryCommand> command = ArgumentCaptor.forClass(CreateJournalEntryCommand.class);
        verify(ledger).post(command.capture());
        assertThat(command.getValue().idempotencyKey()).isEqualTo("provider-callback:MPE-123");
        assertThat(command.getValue().postings()).containsExactly(
                new com.ledgerflow.ledger.application.PostingRequest(clearingId, 1_500),
                new com.ledgerflow.ledger.application.PostingRequest(receiptsId, -1_500));
    }
}
