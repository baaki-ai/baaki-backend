package io.github.baakiai.baaki.client;

import static io.github.baakiai.baaki.TestUsers.signedInAs;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.baakiai.baaki.TestDatabase;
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

/** Each test uses its own person, so their lists don't mix. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class ClientTests {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcClient jdbc;

    @Test
    void addsAClient() {
        assertThat(add("c-asha", "Bluepeak Interiors", "rohan@bluepeak.example")).hasStatus(201);

        assertThat(list("c-asha")).bodyJson().isLenientlyEqualTo("""
            [{"name": "Bluepeak Interiors", "contact": "rohan@bluepeak.example", "tone": null}]
            """);
    }

    @Test
    void savesWhoToGreet() {
        assertThat(post("c-isha", "{\"name\": \"Bluepeak\", \"contactPerson\": \"Rohan\"}")).hasStatus(201);

        assertThat(list("c-isha")).bodyJson().extractingPath("$[0].contactPerson").isEqualTo("Rohan");
    }

    @Test
    void listsClientsByName() {
        add("c-meera", "Zenith", "z@example.com");
        add("c-meera", "acme", "a@example.com");
        add("c-meera", "Kettle", "k@example.com");

        assertThat(list("c-meera")).bodyJson().extractingPath("$[*].name").asArray()
            .containsExactly("acme", "Kettle", "Zenith");
    }

    @Test
    void neverShowsSomeoneElsesClients() {
        add("c-ravi", "Ravi's client", "r@example.com");

        assertThat(list("c-kabir")).hasStatus(200).bodyJson().isStrictlyEqualTo("[]");
    }

    @Test
    void ignoresSomeoneElsesIdInTheRequest() {
        String divya = userId("c-divya");

        assertThat(post("c-zoya", """
            {"userId": "%s", "name": "Planted"}
            """.formatted(divya))).hasStatus(201);

        assertThat(list("c-divya")).bodyJson().isStrictlyEqualTo("[]");
        assertThat(list("c-zoya")).bodyJson().extractingPath("$[*].name").asArray().containsExactly("Planted");
    }

    @ParameterizedTest
    @ValueSource(strings = {"+91 98765 43210", "9876543210", "022-2345-6789", "rohan+work@bluepeak.co.in"})
    void acceptsAnEmailOrAPhoneNumber(String contact) {
        assertThat(add("c-tara", "Bluepeak", contact)).hasStatus(201);
    }

    @Test
    void acceptsAClientWithoutAContact() {
        assertThat(post("c-tara", "{\"name\": \"Bluepeak\"}")).hasStatus(201);
    }

    @ParameterizedTest
    @CsvSource({
        "' ', r@example.com, name",
        "Bluepeak, rohan, contact",
        "Bluepeak, 12345, contact",
        "Bluepeak, a@b@c.com, contact",
        "Bluepeak, '', contact",
    })
    void refusesAWrongValueAndNamesTheField(String name, String contact, String wrongField) {
        assertRefused(add("c-neha", name, contact), wrongField);
    }

    @Test
    void refusesANameThatIsTooLong() {
        assertRefused(add("c-neha", "a".repeat(101), "r@example.com"), "name");
    }

    private static void assertRefused(MvcTestResult result, String wrongField) {
        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors").asMap().containsOnlyKeys(wrongField);
    }

    private String userId(String user) {
        mvc.get().uri("/api/v1/me").with(signedInAs(user)).exchange();
        return jdbc.sql("SELECT user_id FROM app_user WHERE firebase_uid = :uid")
            .param("uid", user + "-id").query(String.class).single();
    }

    private MvcTestResult add(String user, String name, String contact) {
        return post(user, """
            {"name": "%s", "contact": "%s"}
            """.formatted(name, contact));
    }

    private MvcTestResult post(String user, String json) {
        return mvc.post().uri("/api/v1/clients").with(signedInAs(user))
            .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private MvcTestResult list(String user) {
        return mvc.get().uri("/api/v1/clients").with(signedInAs(user)).exchange();
    }
}
