package com.ledgerflow.payment.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ledgerflow.payment.domain.Payment;
import com.ledgerflow.payment.domain.PaymentStatus;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Synchronous provider-gateway adapter. It expects a token response containing
 * {@code access_token} and {@code expires_in}, and a status response containing
 * {@code transactionId}/{@code providerTransactionId} and {@code status}.
 */
@Component
@ConditionalOnProperty(name = "provider.mobile-money.enabled", havingValue = "true")
public class MpesaProviderStatusClient implements ProviderStatusClient {
    private static final Logger log = LoggerFactory.getLogger(MpesaProviderStatusClient.class);
    private final RestClient client;
    private final ObjectMapper mapper;
    private final MobileMoneyProviderProperties properties;
    private final Clock clock;
    private volatile AccessToken cachedToken;

    @Autowired
    public MpesaProviderStatusClient(RestClient.Builder builder, ObjectMapper mapper,
                                     MobileMoneyProviderProperties properties) {
        this(builder, mapper, properties, Clock.systemUTC());
    }

    MpesaProviderStatusClient(RestClient.Builder builder, ObjectMapper mapper,
                              MobileMoneyProviderProperties properties, Clock clock) {
        SimpleClientHttpRequestFactory requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(properties.connectTimeout());
        requests.setReadTimeout(properties.readTimeout());
        this.client = builder.baseUrl(stripTrailingSlash(properties.baseUrl())).requestFactory(requests).build();
        this.mapper = mapper;
        this.properties = properties;
        this.clock = clock;
    }

    MpesaProviderStatusClient(RestClient client, ObjectMapper mapper,
                              MobileMoneyProviderProperties properties, Clock clock) {
        this.client = client;
        this.mapper = mapper;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public ProviderStatusResponse lookup(Payment payment) {
        String correlationId = UUID.randomUUID().toString();
        try {
            String response = client.post()
                    .uri(properties.transactionStatusPath())
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + accessToken())
                    .header("X-Correlation-ID", correlationId)
                    .body(new StatusQuery(payment.getMerchantReference()))
                    .retrieve()
                    .body(String.class);
            return mapStatus(response, payment.getMerchantReference());
        } catch (RestClientException exception) {
            log.warn("Provider status lookup failed; correlationId={}, paymentId={}", correlationId, payment.getId());
            throw new ProviderStatusUnavailableException("Provider status lookup is unavailable");
        }
    }

    private String accessToken() {
        AccessToken token = cachedToken;
        if (token != null && token.expiresAt().isAfter(clock.instant())) {
            return token.value();
        }
        synchronized (this) {
            token = cachedToken;
            if (token != null && token.expiresAt().isAfter(clock.instant())) {
                return token.value();
            }
            try {
                String credentials = properties.consumerKey() + ":" + properties.consumerSecret();
                String payload = client.get()
                        .uri(properties.oauthPath())
                        .header("Authorization", "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8)))
                        .retrieve()
                        .body(String.class);
                JsonNode node = mapper.readTree(payload);
                String value = requiredText(node, "access_token");
                long expiresIn = node.path("expires_in").asLong(300);
                cachedToken = new AccessToken(value, clock.instant().plusSeconds(Math.max(1, expiresIn - 30)));
                return cachedToken.value();
            } catch (RestClientException exception) {
                throw new ProviderStatusUnavailableException("Provider OAuth token request is unavailable");
            } catch (Exception exception) {
                throw new ProviderResponseException("Provider OAuth token response is invalid", exception);
            }
        }
    }

    private ProviderStatusResponse mapStatus(String rawPayload, String merchantReference) {
        try {
            JsonNode node = mapper.readTree(rawPayload);
            String transactionId = text(node, "providerTransactionId", "transactionId", "receiptNumber");
            if (transactionId == null || transactionId.isBlank()) {
                transactionId = "recovery:" + merchantReference;
            }
            String status = requiredText(node, "status").toUpperCase(Locale.ROOT);
            return new ProviderStatusResponse(transactionId, switch (status) {
                case "SUCCEEDED", "SUCCESS", "COMPLETED" -> PaymentStatus.SUCCEEDED;
                case "FAILED", "FAILURE", "CANCELLED" -> PaymentStatus.FAILED;
                case "TIMED_OUT", "TIMEOUT", "EXPIRED" -> PaymentStatus.TIMED_OUT;
                case "PENDING", "PROCESSING" -> PaymentStatus.PENDING;
                default -> throw new ProviderResponseException("Provider returned unsupported payment status: " + status);
            }, rawPayload);
        } catch (ProviderResponseException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ProviderResponseException("Provider transaction status response is invalid", exception);
        }
    }

    private static String stripTrailingSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private static String requiredText(JsonNode node, String field) {
        String value = node.path(field).asText(null);
        if (value == null || value.isBlank()) {
            throw new ProviderResponseException("Provider response is missing " + field);
        }
        return value;
    }

    private static String text(JsonNode node, String... fields) {
        for (String field : fields) {
            String value = node.path(field).asText(null);
            if (value != null && !value.isBlank()) return value;
        }
        return null;
    }

    private record AccessToken(String value, Instant expiresAt) { }
    private record StatusQuery(String merchantReference) { }
}

