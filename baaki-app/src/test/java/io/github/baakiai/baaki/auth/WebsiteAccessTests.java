package io.github.baakiai.baaki.auth;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.baakiai.baaki.TestDatabase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Browsers ask permission with an OPTIONS request before calling the API from another address. */
@SpringBootTest(properties = "baaki.website-url=https://baaki.example")
@Import(TestDatabase.class)
@AutoConfigureMockMvc
class WebsiteAccessTests {

    @Autowired
    MockMvcTester mvc;

    @ParameterizedTest
    @ValueSource(strings = {"GET", "POST", "PUT", "PATCH", "DELETE"})
    void allowsOurWebsite(String method) {
        assertThat(askPermission("https://baaki.example", method)).hasStatus(200)
            .hasHeader("Access-Control-Allow-Origin", "https://baaki.example");
    }

    @Test
    void refusesOtherWebsites() {
        assertThat(askPermission("https://evil.example", "PUT")).hasStatus(403)
            .doesNotContainHeader("Access-Control-Allow-Origin");
    }

    private MvcTestResult askPermission(String website, String method) {
        return mvc.options().uri("/api/v1/me")
            .header("Origin", website)
            .header("Access-Control-Request-Method", method)
            .header("Access-Control-Request-Headers", "authorization, content-type, idempotency-key")
            .exchange();
    }
}
