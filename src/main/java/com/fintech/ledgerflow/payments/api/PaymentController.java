package com.fintech.ledgerflow.payments.api;


import com.fintech.ledgerflow.payments.application.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody CreatePaymentRequest request){
        UUID paymentId = paymentService.initiate(request.merchantReference(), request.phoneNumber(), request.amount());
        return ResponseEntity.created(URI.create("/api/v1/payments/%s".formatted(paymentId)))
        .body(Map.of("id", paymentId, "status", "PENDING"));
    }

}
