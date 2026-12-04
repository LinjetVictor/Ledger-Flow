package com.ledgerflow.payment.api;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ProviderCallbackAuthenticator {
    private final ProviderCallbackSecurityProperties properties;
    private final Clock clock;
    private final Counter accepted;
    private final Counter rejected;

    @Autowired
    public ProviderCallbackAuthenticator(ProviderCallbackSecurityProperties properties, MeterRegistry meters) {
        this(properties, Clock.systemUTC(), meters);
    }

    ProviderCallbackAuthenticator(ProviderCallbackSecurityProperties properties, Clock clock, MeterRegistry meters) {
        this.properties = properties;
        this.clock = clock;
        this.accepted = Counter.builder("ledgerflow.provider.callbacks.accepted").register(meters);
        this.rejected = Counter.builder("ledgerflow.provider.callbacks.rejected").register(meters);
    }

    public void authenticate(String timestampHeader, String signatureHeader, byte[] rawBody) {
        if (!properties.enabled()) {
            accepted.increment();
            return;
        }
        try {
            Instant timestamp = Instant.ofEpochSecond(Long.parseLong(timestampHeader));
            if (Duration.between(timestamp, clock.instant()).abs().compareTo(properties.replayWindow()) > 0) {
                reject("Provider callback timestamp is outside the replay window");
            }
            byte[] expected = hmac(timestampHeader + "." + new String(rawBody, StandardCharsets.UTF_8));
            byte[] provided = hexToBytes(signatureHeader);
            if (!MessageDigest.isEqual(expected, provided)) {
                reject("Provider callback signature is invalid");
            }
            accepted.increment();
        } catch (InvalidProviderCallbackSignatureException exception) {
            throw exception;
        } catch (Exception exception) {
            reject("Provider callback authentication headers are invalid");
        }
    }

    private byte[] hmac(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(properties.hmacSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    }

    private byte[] hexToBytes(String hex) {
        if (hex == null || (hex.length() & 1) != 0 || !hex.matches("[0-9a-fA-F]+")) {
            throw new IllegalArgumentException("Invalid hexadecimal signature");
        }
        byte[] bytes = new byte[hex.length() / 2];
        for (int index = 0; index < bytes.length; index++) {
            bytes[index] = (byte) Integer.parseInt(hex.substring(index * 2, index * 2 + 2), 16);
        }
        return bytes;
    }

    private void reject(String message) {
        rejected.increment();
        throw new InvalidProviderCallbackSignatureException(message);
    }
}
