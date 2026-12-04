package com.ledgerflow.payment.application;

import com.ledgerflow.ledger.application.CreateJournalEntryCommand;
import com.ledgerflow.ledger.application.LedgerService;
import com.ledgerflow.ledger.application.PostingRequest;
import com.ledgerflow.ledger.domain.Account;
import com.ledgerflow.ledger.domain.AccountRepository;
import com.ledgerflow.payment.domain.Payment;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PaymentSettlementService {

    private final LedgerService ledger;
    private final AccountRepository accounts;
    private final SettlementAccountProperties settlementAccounts;

    public PaymentSettlementService(LedgerService ledger, AccountRepository accounts,
                                    SettlementAccountProperties settlementAccounts) {
        this.ledger = ledger;
        this.accounts = accounts;
        this.settlementAccounts = settlementAccounts;
    }

    public void settleSucceededPayment(Payment payment, String providerTransactionId) {
        Account clearing = account(settlementAccounts.clearingAccountCode());
        Account receipts = account(settlementAccounts.receiptsAccountCode());
        long amount = payment.getAmountMinor();

        ledger.post(new CreateJournalEntryCommand(
                "provider-callback:" + providerTransactionId,
                "Settlement for payment " + payment.getId(),
                List.of(
                        new PostingRequest(clearing.getId(), amount),
                        new PostingRequest(receipts.getId(), -amount))));
    }

    private Account account(String code) {
        return accounts.findByCode(code)
                .orElseThrow(() -> new SettlementConfigurationException("Settlement account '%s' does not exist".formatted(code)));
    }
}
