package io.github.baakiai.baaki.client;

import static io.github.baakiai.baaki.TestUsers.signedInAs;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import io.github.baakiai.baaki.TestDatabase;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class ClientToneTests {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcClient jdbc;

    String bluepeak;

    @BeforeEach
    void ashaHasAClient() throws Exception {
        bluepeak = JsonPath.read(mvc.post().uri("/api/v1/clients").with(signedInAs("t-asha"))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\": \"Bluepeak\", \"contact\": \"rohan@bluepeak.example\"}")
            .exchange().getResponse().getContentAsString(), "$.clientId");
    }

    @Test
    void setsAToneAndLeavesTheRestAlone() {
        assertThat(change("t-asha", bluepeak, "{\"tone\": \"gentle\"}")).hasStatus(200);

        assertThat(savedClient()).isEqualTo("Bluepeak, rohan@bluepeak.example, gentle");
    }

    @Test
    void goesBackToTheUsualTone() {
        change("t-asha", bluepeak, "{\"tone\": \"firm\"}");

        assertThat(change("t-asha", bluepeak, "{\"tone\": null}")).hasStatus(200);

        assertThat(savedClient()).isEqualTo("Bluepeak, rohan@bluepeak.example, null");
    }

    @Test
    void refusesAWrongTone() {
        change("t-asha", bluepeak, "{\"tone\": \"firm\"}");

        MvcTestResult result = change("t-asha", bluepeak, "{\"tone\": \"angry\"}");

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors").asMap().containsOnlyKeys("tone");
        assertThat(savedClient()).endsWith("firm");
    }

    @Test
    void forgettingTheToneDoesNotClearIt() {
        change("t-asha", bluepeak, "{\"tone\": \"firm\"}");

        assertThat(change("t-asha", bluepeak, "{}")).hasStatus(400);

        assertThat(savedClient()).endsWith("firm");
    }

    @Test
    void someoneElsesClientLooksLikeOneThatDoesNotExist() throws Exception {
        MvcTestResult notHis = change("t-ravi", bluepeak, "{\"tone\": \"firm\"}");
        MvcTestResult notReal = change("t-ravi", UUID.randomUUID().toString(), "{\"tone\": \"firm\"}");

        assertThat(notHis).hasStatus(404);
        assertThat(notReal).hasStatus(404);
        assertThat(notHis.getResponse().getContentAsString()).isEqualTo(notReal.getResponse().getContentAsString());
        assertThat(savedClient()).endsWith("null");
    }

    private MvcTestResult change(String user, String clientId, String json) {
        return mvc.patch().uri("/api/v1/clients/{id}", clientId).with(signedInAs(user))
            .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private String savedClient() {
        return jdbc.sql("SELECT concat_ws(', ', name, contact, coalesce(tone, 'null')) FROM client WHERE client_id = :id")
            .param("id", UUID.fromString(bluepeak)).query(String.class).single();
    }
}
