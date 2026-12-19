package io.github.baakiai.baaki.auth;

import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import java.time.Instant;
import java.util.Date;

/** Writes unsigned tokens like the ones the Firebase emulator gives out. */
final class TestTokens {

    static String valid() {
        return token("demo-baaki", Instant.now().plusSeconds(3600));
    }

    static String expired() {
        return token("demo-baaki", Instant.now().minusSeconds(3600));
    }

    static String forAnotherApp() {
        return token("another-app", Instant.now().plusSeconds(3600));
    }

    private static String token(String app, Instant expiresAt) {
        return "Bearer " + new PlainJWT(new JWTClaimsSet.Builder()
            .subject("asha-id")
            .issuer("https://securetoken.google.com/demo-baaki")
            .audience(app)
            .issueTime(Date.from(expiresAt.minusSeconds(3600)))
            .expirationTime(Date.from(expiresAt))
            .build()).serialize();
    }

    private TestTokens() {
    }
}
