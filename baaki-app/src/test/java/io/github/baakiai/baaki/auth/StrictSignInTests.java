package io.github.baakiai.baaki.auth;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.baakiai.baaki.TestDatabase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** The default mode, which is also what runs live. */
@SpringBootTest
@Import(TestDatabase.class)
@AutoConfigureMockMvc
class StrictSignInTests {

    @Autowired
    MockMvcTester mvc;

    @Test
    void refusesARequestWithoutAToken() {
        assertThat(mvc.get().uri("/api/v1/me")).hasStatus(401);
    }

    @Test
    void refusesAnUnsignedToken() {
        assertThat(mvc.get().uri("/api/v1/me").header("Authorization", TestTokens.valid())).hasStatus(401);
    }

    @Test
    void keepsHealthOpen() {
        assertThat(mvc.get().uri("/actuator/health/liveness")).hasStatus(200);
    }
}
