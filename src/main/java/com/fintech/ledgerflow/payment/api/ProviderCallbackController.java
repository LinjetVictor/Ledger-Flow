package com.fintech.ledgerflow.payment.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.ledgerflow.payment.application.ProviderCallbackCommand;
import com.fintech.ledgerflow.payment.application.ProviderCallbackService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/provider/callbacks")
public class ProviderCallbackController {
    private final ProviderCallbackService callbacks;
    private final ObjectMapper objectMapper;

    public ProviderCallbackController(ProviderCallbackService callbacks, ObjectMapper objectMapper) {
        this.callbacks = callbacks;
        this.objectMapper = objectMapper;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> receive(@Valid @RequestBody ProviderCallbackRequest request) {
        ProviderCallbackService.CallbackOutcome outcome = callbacks.receive(new ProviderCallbackCommand(
                request.providerTransactionId(), request.paymentId(), request.status(), rawPayload(request)));
        return ResponseEntity.ok(Map.of("result", outcome.name()));
    }

    private String rawPayload(ProviderCallbackRequest request) {
        try {
            return objectMapper.writeValueAsString(request);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not serialize provider callback", exception);
        }
    }
}
