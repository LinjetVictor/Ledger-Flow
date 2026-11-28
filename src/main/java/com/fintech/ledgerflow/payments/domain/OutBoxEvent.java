package com.fintech.ledgerflow.payments.domain;


import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table
public class OutBoxEvent {

    @Id
    private UUID id;
    private String aggregateType;
    private UUID aggregateId;
    private String payload;
    private String eventType;

    protected OutBoxEvent() {}

    public OutBoxEvent(UUID id, String aggregateType, UUID aggregateId, String payload, String eventType) {
        this.id = id;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.payload = payload;
        this.eventType = eventType;
    }

}
