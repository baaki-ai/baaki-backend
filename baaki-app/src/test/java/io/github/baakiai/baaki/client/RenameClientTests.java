package io.github.baakiai.baaki.client;

import static io.github.baakiai.baaki.TestUsers.signedInAs;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import io.github.baakiai.baaki.TestDatabase;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class RenameClientTests {

    @Autowired
    MockMvcTester mvc;

    String asha;
    String bluepeak;

    @BeforeEach
    void ashaHasAClientWithAnInvoice() throws Exception {
        asha = "rename-asha-" + UUID.randomUUID();
        bluepeak = JsonPath.read(post("/api/v1/clients", """
            {"name": "Bluepaek", "contactPerson": "Rohan", "contact": "98765 43210"}
            """).getResponse().getContentAsString(), "$.clientId");
        post("/api/v1/invoices", """
            {"clientId": "%s", "work": "Website design", "amountPaise": 100, "dueDate": "2020-01-10"}
            """.formatted(bluepeak));
    }

    @Test
    void theNewNameShowsEverywhereAndTheRestStays() {
        assertThat(rename(asha, "Bluepeak")).hasStatus(200).bodyJson().isLenientlyEqualTo("""
            {"clientId": "%s", "name": "Bluepeak", "contactPerson": "Rohan", "contact": "+919876543210"}
            """.formatted(bluepeak));

        assertThat(get("/api/v1/clients")).bodyJson().isLenientlyEqualTo("[{\"name\": \"Bluepeak\"}]");
        assertThat(get("/api/v1/invoices")).bodyJson().isLenientlyEqualTo("[{\"clientName\": \"Bluepeak\"}]");
        assertThat(get("/api/v1/today")).bodyJson()
            .isLenientlyEqualTo("{\"invoices\": [{\"clientName\": \"Bluepeak\"}]}");
    }

    @Test
    void twoClientsMayHaveTheSameName() {
        post("/api/v1/clients", "{\"name\": \"Bluepeak\"}");

        assertThat(rename(asha, "Bluepeak")).hasStatus(200);

        assertThat(get("/api/v1/clients")).bodyJson().extractingPath("$[*].name").asArray()
            .containsExactly("Bluepeak", "Bluepeak");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  "})
    void refusesAnEmptyName(String name) {
        assertRefused(name);
    }

    @Test
    void refusesANameThatIsTooLong() {
        assertRefused("a".repeat(101));
    }

    @Test
    void someoneElsesClientIsNotFound() {
        assertThat(rename("rename-ravi", "Mine now")).hasStatus(404);

        assertThat(get("/api/v1/clients")).bodyJson().isLenientlyEqualTo("[{\"name\": \"Bluepaek\"}]");
    }

    private void assertRefused(String name) {
        MvcTestResult result = rename(asha, name);

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors").asMap().containsOnlyKeys("name");
    }

    private MvcTestResult rename(String user, String name) {
        return mvc.put().uri("/api/v1/clients/{id}/name", bluepeak).with(signedInAs(user))
            .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"%s\"}".formatted(name)).exchange();
    }

    private MvcTestResult get(String address) {
        return mvc.get().uri(address).with(signedInAs(asha)).exchange();
    }

    private MvcTestResult post(String address, String json) {
        return mvc.post().uri(address).with(signedInAs(asha)).header("Idempotency-Key", UUID.randomUUID())
            .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }
}
