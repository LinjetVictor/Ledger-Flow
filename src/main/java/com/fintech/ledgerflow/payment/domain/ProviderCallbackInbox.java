package com.fintech.ledgerflow.payment.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "provider_callback_inbox")
public class ProviderCallbackInbox {
    @Id
    private UUID id;

    protected ProviderCallbackInbox() {
    }
}
