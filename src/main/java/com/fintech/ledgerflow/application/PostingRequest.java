package com.fintech.ledgerflow.application;

import java.util.UUID;

public record PostingRequest(UUID account, long amount) {
}
