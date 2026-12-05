package com.ledgerflow.payment.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ledgerflow.payment.application.ProviderCallbackCommand;
import com.ledgerflow.payment.application.ProviderCallbackService;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/provider/callbacks")
public class ProviderCallbackController {
    private final ProviderCallbackService callbacks;
    private final ObjectMapper objectMapper;
    private final ProviderCallbackAuthenticator authenticator;
    private final Validator validator;

    public ProviderCallbackController(ProviderCallbackService callbacks, ObjectMapper objectMapper,
                                      ProviderCallbackAuthenticator authenticator, Validator validator) {
        this.callbacks = callbacks;
        this.objectMapper = objectMapper;
        this.authenticator = authenticator;
        this.validator = validator;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> receive(
            @RequestHeader(value = "X-Provider-Timestamp", required = false) String timestamp,
            @RequestHeader(value = "X-Provider-Signature", required = false) String signature,
            @RequestBody byte[] rawBody) {
        authenticator.authenticate(timestamp, signature, rawBody);
        ProviderCallbackRequest request = readRequest(rawBody);
        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        ProviderCallbackService.CallbackOutcome outcome = callbacks.receive(new ProviderCallbackCommand(
                request.providerTransactionId(), request.paymentId(), request.status(), new String(rawBody, StandardCharsets.UTF_8)));
        return ResponseEntity.ok(Map.of("result", outcome.name()));
    }

    private ProviderCallbackRequest readRequest(byte[] rawBody) {
        try {
            return objectMapper.readValue(rawBody, ProviderCallbackRequest.class);
        } catch (Exception exception) {
            throw new IllegalArgumentException("Provider callback body is invalid", exception);
        }
    }
}
