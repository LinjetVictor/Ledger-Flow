package com.ledgerflow.shared.api;

import com.ledgerflow.ledger.application.LedgerValidationException;
import com.ledgerflow.payment.api.InvalidProviderCallbackSignatureException;
import com.ledgerflow.payment.application.PaymentNotFoundException;
import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(InvalidProviderCallbackSignatureException.class)
    ProblemDetail invalidSignature(InvalidProviderCallbackSignatureException exception) {
        return problem(HttpStatus.UNAUTHORIZED, "Invalid provider callback", exception.getMessage());
    }

    @ExceptionHandler({IllegalArgumentException.class, ConstraintViolationException.class, MethodArgumentTypeMismatchException.class})
    ProblemDetail invalidRequest(Exception exception) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid request", exception.getMessage());
    }

    @ExceptionHandler(LedgerValidationException.class)
    ProblemDetail invalidLedgerEntry(LedgerValidationException exception) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, "Ledger entry rejected", exception.getMessage());
    }

    @ExceptionHandler(PaymentNotFoundException.class)
    ProblemDetail paymentNotFound(PaymentNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "Payment not found", exception.getMessage());
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail result = ProblemDetail.forStatusAndDetail(status, detail);
        result.setTitle(title);
        result.setType(URI.create("https://ledgerflow.dev/problems/" + status.value()));
        return result;
    }
}
