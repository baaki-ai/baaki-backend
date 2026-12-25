package io.github.baakiai.baaki.error;

import static io.github.baakiai.baaki.TestUsers.signedInAs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.baakiai.baaki.TestDatabase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
@Import({TestDatabase.class, ErrorTests.BrokenController.class})
class ErrorTests {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcClient jdbc;

    @Test
    void hidesOurOwnFailuresFromTheCallerButLogsThem(CapturedOutput output) {
        MvcTestResult result = mvc.get().uri("/api/v1/broken").with(signedInAs("asha")).exchange();

        assertThat(result).hasStatus(500).bodyText()
            .contains("Something went wrong on our side").doesNotContain("secret detail");
        assertThat(output).contains("ERROR", "uri=/api/v1/broken", "IllegalStateException: secret detail");
    }

    @Test
    void answersBrokenJsonWithoutLoggingAnError(CapturedOutput output) {
        MvcTestResult result = mvc.post().uri("/api/v1/clients").with(signedInAs("asha"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"name\": ").exchange();

        assertThat(result).hasStatus(400).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(output).doesNotContain("uri=/api/v1/clients", "JSON parse error");
    }

    @Test
    void logsTheClientsIdButNeverTheirDetails(CapturedOutput output) {
        assertThat(mvc.post().uri("/api/v1/clients").with(signedInAs("asha"))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\": \"Bluepeak\", \"contact\": \"rohan@bluepeak.example\"}")).hasStatus(201);

        assertThat(output).contains("Client added: userId=").doesNotContain("Bluepeak", "rohan@");
    }

    @Test
    void databaseErrorsDoNotRepeatTheRow() {
        assertThatThrownBy(() -> jdbc.sql("""
                INSERT INTO client (user_id, client_id, name, contact)
                VALUES (gen_random_uuid(), gen_random_uuid(), NULL, :contact)
                """)
            .param("contact", "rohan@bluepeak.example").update())
            .hasMessageContaining("null value").message().doesNotContain("rohan@");
    }

    @RestController
    static class BrokenController {

        @GetMapping("/api/v1/broken")
        void fail() {
            throw new IllegalStateException("secret detail");
        }
    }
}
