package io.github.baakiai.baaki.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** The laptop mode, which accepts tokens from the Firebase emulator. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class LocalSignInTests {

    @Autowired
    MockMvcTester mvc;

    @Test
    void acceptsAnEmulatorToken() {
        // 404 means the token was accepted; the page itself doesn't exist yet
        assertThat(mvc.get().uri("/api/v1/me").header("Authorization", TestTokens.valid())).hasStatus(404);
    }

    @Test
    void refusesARequestWithoutAToken() {
        assertThat(mvc.get().uri("/api/v1/me")).hasStatus(401);
    }

    @Test
    void refusesAnExpiredToken() {
        assertThat(mvc.get().uri("/api/v1/me").header("Authorization", TestTokens.expired())).hasStatus(401);
    }

    @Test
    void refusesATokenForAnotherApp() {
        assertThat(mvc.get().uri("/api/v1/me").header("Authorization", TestTokens.forAnotherApp())).hasStatus(401);
    }
}
