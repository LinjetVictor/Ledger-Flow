package com.fintech.ledgerflow.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "accounts")
public class Account {
    @Id
    private UUID id;
    private String name;
    private String code;

    protected Account() {}
    public Account(String name, String code) {
        this.name = name;
        this.code = code;
    }

    public  Account(UUID id, String name, String code) {
        this.id = id;
        this.name = name;
        this.code = code;
    }

    public UUID getId() {
        return id;
    }
    




}
