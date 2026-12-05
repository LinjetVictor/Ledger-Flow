package com.ledgerflow.payment.api;

import com.ledgerflow.payment.application.PaymentService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final PaymentService payments;

    public PaymentController(PaymentService payments) {
        this.payments = payments;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody CreatePaymentRequest request) {
        UUID paymentId = payments.initiate(request.merchantReference(), request.amountMinor(), request.phoneNumber());
        return ResponseEntity.created(URI.create("/api/v1/payments/" + paymentId))
                .body(Map.of("id", paymentId, "status", "PENDING"));
    }

    @GetMapping("/{paymentId}")
    public ResponseEntity<PaymentResponse> get(@PathVariable UUID paymentId) {
        return ResponseEntity.ok(PaymentResponse.from(payments.get(paymentId)));
    }
}
