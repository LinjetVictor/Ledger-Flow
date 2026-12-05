package com.ledgerflow.payment.api;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

class ProviderCallbackAuthenticatorTest {
    private static final Instant NOW = Instant.parse("2026-12-05T12:00:00Z");
    private static final String SECRET = "test-provider-secret";

    @Test
    void acceptsValidCurrentHmacSignature() throws Exception {
        String timestamp = String.valueOf(NOW.getEpochSecond());
        byte[] body = "{\"providerTransactionId\":\"MPE-1\"}".getBytes(StandardCharsets.UTF_8);

        authenticator().authenticate(timestamp, signature(timestamp, body), body);
    }

    @Test
    void rejectsInvalidSignature() {
        byte[] body = "{}".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> authenticator().authenticate(String.valueOf(NOW.getEpochSecond()), "00", body))
                .isInstanceOf(InvalidProviderCallbackSignatureException.class)
                .hasMessageContaining("signature");
    }

    @Test
    void rejectsCallbackOutsideReplayWindow() throws Exception {
        String timestamp = String.valueOf(NOW.minus(Duration.ofMinutes(6)).getEpochSecond());
        byte[] body = "{}".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> authenticator().authenticate(timestamp, signature(timestamp, body), body))
                .isInstanceOf(InvalidProviderCallbackSignatureException.class)
                .hasMessageContaining("replay");
    }

    private ProviderCallbackAuthenticator authenticator() {
        return new ProviderCallbackAuthenticator(new ProviderCallbackSecurityProperties(true, SECRET, Duration.ofMinutes(5)),
                Clock.fixed(NOW, ZoneOffset.UTC), new SimpleMeterRegistry());
    }

    private String signature(String timestamp, byte[] body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hash = mac.doFinal((timestamp + "." + new String(body, StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8));
        StringBuilder encoded = new StringBuilder();
        for (byte value : hash) {
            encoded.append(String.format("%02x", value));
        }
        return encoded.toString();
    }
}
