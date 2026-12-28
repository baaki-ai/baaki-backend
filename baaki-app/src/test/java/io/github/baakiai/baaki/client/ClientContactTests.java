package io.github.baakiai.baaki.client;

import static io.github.baakiai.baaki.TestUsers.signedInAs;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import io.github.baakiai.baaki.TestDatabase;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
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
class ClientContactTests {

    private static final String ROHAN = "{\"contactPerson\": \"Rohan\", \"contact\": \"98765 43210\"}";

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcClient jdbc;

    String bluepeak;

    @BeforeEach
    void ashaHasAFirmClient() throws Exception {
        bluepeak = JsonPath.read(mvc.post().uri("/api/v1/clients").with(signedInAs("p-asha"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Bluepeak\"}")
            .exchange().getResponse().getContentAsString(), "$.clientId");
        mvc.patch().uri("/api/v1/clients/{id}", bluepeak).with(signedInAs("p-asha"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"tone\": \"firm\"}").exchange();
    }

    @Test
    void savesTheContactAndLeavesTheRestAlone() {
        assertThat(change("p-asha", bluepeak, ROHAN)).hasStatus(200).bodyJson().isLenientlyEqualTo("""
            {"name": "Bluepeak", "contactPerson": "Rohan", "contact": "+919876543210", "tone": "firm"}
            """);

        assertThat(savedClient()).isEqualTo("Bluepeak, Rohan, +919876543210, firm");
    }

    @ParameterizedTest
    @CsvSource({
        "98765-43210, +919876543210",
        "098765 43210, +919876543210",
        "91 98765 43210, +919876543210",
        "+44 7911 123456, +447911123456",
        "0044 7911 123456, +447911123456",
        "+1 (212) 456-7890, +12124567890",
        "Rohan.K@bluepeak.example, Rohan.K@bluepeak.example",
    })
    void savesPhoneNumbersInOneFormat(String typed, String saved) {
        String json = "{\"contactPerson\": \"Rohan\", \"contact\": \"%s\"}".formatted(typed);

        assertThat(change("p-asha", bluepeak, json)).hasStatus(200);

        assertThat(savedClient()).isEqualTo("Bluepeak, Rohan, %s, firm".formatted(saved));
    }

    @Test
    void clearsTheContact() {
        change("p-asha", bluepeak, ROHAN);

        assertThat(change("p-asha", bluepeak, "{\"contactPerson\": null, \"contact\": null}")).hasStatus(200);

        assertThat(savedClient()).isEqualTo("Bluepeak, null, null, firm");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"contact\": \"98765 43210\"}", "{\"contactPerson\": \"Meera\"}"})
    void forgettingAValueDoesNotClearIt(String json) {
        change("p-asha", bluepeak, ROHAN);

        assertThat(change("p-asha", bluepeak, json)).hasStatus(400);

        assertThat(savedClient()).isEqualTo("Bluepeak, Rohan, +919876543210, firm");
    }

    @ParameterizedTest
    @CsvSource({
        "' ', 98765 43210, contactPerson",
        "Rohan, 98765 4321, contact",
        "Rohan, 98765 432101, contact",
        "Rohan, 00000 00000, contact",
        "Rohan, +44 98765 43210, contact",
        "Rohan, call 98765 43210, contact",
        "Rohan, rohan@, contact",
        "Rohan, '', contact",
    })
    void refusesAWrongValueAndNamesTheField(String person, String contact, String wrongField) {
        assertRefused(person, contact, wrongField);
    }

    @Test
    void refusesAPersonWhoseNameIsTooLong() {
        assertRefused("a".repeat(101), "98765 43210", "contactPerson");
    }

    @Test
    void someoneElsesClientLooksLikeOneThatDoesNotExist() throws Exception {
        MvcTestResult notHis = change("p-ravi", bluepeak, ROHAN);
        MvcTestResult notReal = change("p-ravi", UUID.randomUUID().toString(), ROHAN);

        assertThat(notHis).hasStatus(404);
        assertThat(notReal).hasStatus(404);
        assertThat(notHis.getResponse().getContentAsString()).contains("Client not found");
        assertThat(savedClient()).isEqualTo("Bluepeak, null, null, firm");
    }

    private void assertRefused(String person, String contact, String wrongField) {
        MvcTestResult result = change("p-asha", bluepeak, """
            {"contactPerson": "%s", "contact": "%s"}
            """.formatted(person, contact));

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors").asMap().containsOnlyKeys(wrongField);
        assertThat(savedClient()).isEqualTo("Bluepeak, null, null, firm");
    }

    private MvcTestResult change(String user, String clientId, String json) {
        return mvc.put().uri("/api/v1/clients/{id}/contact", clientId).with(signedInAs(user))
            .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private String savedClient() {
        return jdbc.sql("""
                        SELECT concat_ws(', ', name, coalesce(contact_person, 'null'), coalesce(contact, 'null'), tone)
                        FROM client
                        WHERE client_id = :id
                        """)
            .param("id", UUID.fromString(bluepeak)).query(String.class).single();
    }
}
