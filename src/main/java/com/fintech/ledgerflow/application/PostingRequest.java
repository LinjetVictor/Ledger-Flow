package com.example.app.application;

import java.util.UUID;

public record PostingRequest(UUID account, long amount) {
}
