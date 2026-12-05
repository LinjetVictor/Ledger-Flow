package com.ledgerflow.reconciliation.api;

import com.ledgerflow.reconciliation.application.ReconciliationResolutionService;
import com.ledgerflow.reconciliation.application.ReconciliationService;
import com.ledgerflow.reconciliation.application.StatementImportCommand;
import com.ledgerflow.reconciliation.application.StatementImportResult;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reconciliation")
public class ReconciliationController {
    private final ReconciliationService reconciliation;
    private final ReconciliationResolutionService resolution;

    public ReconciliationController(ReconciliationService reconciliation, ReconciliationResolutionService resolution) {
        this.reconciliation = reconciliation;
        this.resolution = resolution;
    }

    @PostMapping("/statements")
    public ResponseEntity<Map<String, String>> importStatement(@Valid @RequestBody ProviderStatementTransactionRequest request) {
        StatementImportResult result = reconciliation.importTransaction(new StatementImportCommand(
                request.providerTransactionId(), request.amountMinor(), request.phoneNumber(), request.occurredAt()));
        return ResponseEntity.ok(Map.of("result", result.name()));
    }

    @PostMapping("/breaks/{breakId}/resolve")
    public ResponseEntity<Map<String, UUID>> resolve(@PathVariable UUID breakId, @Valid @RequestBody ResolveBreakRequest request) {
        UUID entryId = resolution.resolveWithAdjustment(breakId, request.debitAccountId(), request.creditAccountId(),
                request.amountMinor(), request.description());
        return ResponseEntity.ok(Map.of("journalEntryId", entryId));
    }
}
