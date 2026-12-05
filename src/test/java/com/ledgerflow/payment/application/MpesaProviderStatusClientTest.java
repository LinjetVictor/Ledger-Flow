package com.ledgerflow.payment.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ledgerflow.payment.domain.Payment;
import com.ledgerflow.payment.domain.PaymentStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class MpesaProviderStatusClientTest {
    private MockRestServiceServer server;
    private MpesaProviderStatusClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new MpesaProviderStatusClient(builder.baseUrl("https://provider.example").build(), new ObjectMapper(), properties(),
                Clock.fixed(Instant.parse("2026-12-05T12:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void obtainsOAuthTokenAndMapsSuccessfulStatus() {
        server.expect(requestTo("https://provider.example/oauth/v1/generate?grant_type=client_credentials"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Basic Y2xpZW50LWtleTpjbGllbnQtc2VjcmV0"))
                .andRespond(withSuccess("{\"access_token\":\"token-123\",\"expires_in\":3600}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://provider.example/transaction-status"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer token-123"))
                .andRespond(withSuccess("{\"transactionId\":\"MPE-123\",\"status\":\"COMPLETED\"}", MediaType.APPLICATION_JSON));

        ProviderStatusResponse result = client.lookup(payment());

        assertThat(result.providerTransactionId()).isEqualTo("MPE-123");
        assertThat(result.status()).isEqualTo(PaymentStatus.SUCCEEDED);
        server.verify();
    }

    @Test
    void mapsProviderFailureToFailedPayment() {
        server.expect(requestTo("https://provider.example/oauth/v1/generate?grant_type=client_credentials"))
                .andRespond(withSuccess("{\"access_token\":\"token-123\",\"expires_in\":3600}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://provider.example/transaction-status"))
                .andRespond(withSuccess("{\"providerTransactionId\":\"MPE-124\",\"status\":\"FAILED\"}", MediaType.APPLICATION_JSON));

        assertThat(client.lookup(payment()).status()).isEqualTo(PaymentStatus.FAILED);
        server.verify();
    }

    @Test
    void rejectsUnsupportedProviderStatus() {
        server.expect(requestTo("https://provider.example/oauth/v1/generate?grant_type=client_credentials"))
                .andRespond(withSuccess("{\"access_token\":\"token-123\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://provider.example/transaction-status"))
                .andRespond(withSuccess("{\"status\":\"UNKNOWN\"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.lookup(payment()))
                .isInstanceOf(ProviderResponseException.class)
                .hasMessageContaining("unsupported");
    }

    private MobileMoneyProviderProperties properties() {
        return new MobileMoneyProviderProperties(true, "https://provider.example", "client-key", "client-secret",
                "/oauth/v1/generate?grant_type=client_credentials", "/transaction-status", Duration.ofSeconds(3), Duration.ofSeconds(10));
    }

    private Payment payment() {
        return new Payment(java.util.UUID.randomUUID(), "ORDER-123", 1_500, "254700000000");
    }
}
