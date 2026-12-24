package io.github.baakiai.baaki.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class SetupTests {

    @Autowired
    MockMvcTester mvc;

    @Test
    void savesTheSetup() {
        assertThat(mvc.get().uri("/api/v1/me").with(signedInAs("asha")))
            .bodyJson().extractingPath("$.setupComplete").isEqualTo(false);

        assertThat(save("asha", "Asha Rao", "Thanks, Asha", "gentle")).hasStatus(200);

        assertThat(mvc.get().uri("/api/v1/me").with(signedInAs("asha"))).bodyJson().isLenientlyEqualTo("""
            {"name": "Asha Rao", "signOff": "Thanks, Asha", "tone": "gentle", "setupComplete": true}
            """);
    }

    @ParameterizedTest
    @CsvSource({
        "'', Thanks, gentle, name",
        "Asha, ' ', gentle, signOff",
        "Asha, Thanks, angry, tone",
    })
    void refusesAWrongValueAndNamesTheField(String name, String signOff, String tone, String wrongField) {
        assertRefused(save("ravi", name, signOff, tone), wrongField);
    }

    @Test
    void refusesValuesThatAreTooLong() {
        assertRefused(save("ravi", "a".repeat(101), "a".repeat(101), "gentle"), "name", "signOff");
    }

    @Test
    void refusesMissingFields() {
        assertRefused(put("ravi", "{}"), "name", "signOff", "tone");
    }

    private static void assertRefused(MvcTestResult result, String... wrongFields) {
        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors").asMap().containsOnlyKeys(wrongFields);
    }

    private MvcTestResult save(String user, String name, String signOff, String tone) {
        return put(user, """
            {"name": "%s", "signOff": "%s", "tone": "%s"}
            """.formatted(name, signOff, tone));
    }

    private MvcTestResult put(String user, String json) {
        return mvc.put().uri("/api/v1/me").with(signedInAs(user))
            .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private static RequestPostProcessor signedInAs(String user) {
        return jwt().jwt(token -> token.subject(user + "-id").claim("email", user + "@example.com"));
    }
}
