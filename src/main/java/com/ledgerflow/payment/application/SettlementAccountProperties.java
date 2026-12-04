package com.ledgerflow.payment.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("ledger.settlement")
public record SettlementAccountProperties(String clearingAccountCode, String receiptsAccountCode) {
}
