package io.github.baakiai.baaki.export;

import static io.github.baakiai.baaki.TestUsers.signedInAs;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import io.github.baakiai.baaki.TestDatabase;
import java.time.LocalDate;
import java.util.List;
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

/** Asha and Ravi both use Baaki. Asha takes her data, then leaves. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class AccountDataTests {

    private static final LocalDate PROMISED_ON = LocalDate.now().plusDays(30);

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcClient jdbc;

    String asha;
    String ravi;

    @BeforeEach
    void bothHaveSavedOneOfEverything() {
        asha = "leaving-asha-" + UUID.randomUUID();
        ravi = "staying-ravi-" + UUID.randomUUID();
        saveOneOfEverything(asha, "Bluepeak");
        saveOneOfEverything(ravi, "Kettle");
    }

    @Test
    void theFileHasEverythingOfTheirsAndNothingOfOthers() {
        post(asha, "/api/v1/clients", "{\"name\": \"Sunrise\"}");
        addInvoice(asha, clientId(asha), "Logo");

        MvcTestResult file = mvc.get().uri("/api/v1/me/export").with(signedInAs(asha)).exchange();

        assertThat(file).hasStatus(200).bodyJson().isLenientlyEqualTo("""
            {
              "account": {"email": "%s@example.com"},
              "clients": [{"name": "Bluepeak"}, {"name": "Sunrise"}],
              "invoices": [
                {"invoice": {"work": "Logo"}, "payments": [], "history": [{"type": "CREATED"}]},
                {
                  "invoice": {"work": "Website", "clientName": "Bluepeak", "amountPaise": 100, "owedPaise": 60},
                  "payments": [{"amountPaise": 40, "paidOn": "2026-01-05"}],
                  "history": [
                    {"type": "CREATED"},
                    {"type": "PART_PAID"},
                    {"type": "REMINDER_SENT", "text": "Hi Bluepeak"},
                    {"type": "CLIENT_PROMISED", "text": "Soon, Bluepeak", "promisedOn": "%s"}
                  ]
                }
              ]
            }
            """.formatted(asha, PROMISED_ON));
        // The comparison above ignores the order of lists
        assertThat(file).bodyJson().extractingPath("$.invoices[*].invoice.work").asArray()
            .containsExactly("Logo", "Website");
        assertThat(file).bodyJson().extractingPath("$.invoices[1].history[*].type").asArray()
            .containsExactly("CREATED", "PART_PAID", "REMINDER_SENT", "CLIENT_PROMISED");
        assertThat(file).bodyText().doesNotContain("Kettle", ravi);
    }

    @Test
    void someoneNewCanDownloadTooEvenWithNothingSaved() {
        assertThat(mvc.get().uri("/api/v1/me/export").with(signedInAs("new-" + UUID.randomUUID())))
            .hasStatus(200).bodyJson().isLenientlyEqualTo("{\"clients\": [], \"invoices\": []}");
    }

    @Test
    void deletingTheAccountLeavesNothingBehind() {
        String ashaId = userId(asha);
        String ravisData = rowsOf(userId(ravi));
        assertThat(rowsOf(ashaId)).doesNotContain("=0");

        assertThat(deleteAccount(asha)).hasStatus(204);

        assertThat(rowsOf(ashaId)).doesNotContainPattern("=[1-9]");
        assertThat(rowsOf(userId(ravi))).isEqualTo(ravisData);
    }

    @Test
    void deletingTwiceIsFineAndCreatesNothing() {
        deleteAccount(asha);

        assertThat(deleteAccount(asha)).hasStatus(204);

        assertThat(jdbc.sql("SELECT count(*) FROM app_user WHERE firebase_uid = :uid").param("uid", asha + "-id")
            .query(Integer.class).single()).isZero();
    }

    @Test
    void comingBackLaterStartsAnEmptyAccount() {
        String before = userId(asha);
        deleteAccount(asha);

        assertThat(mvc.get().uri("/api/v1/clients").with(signedInAs(asha))).hasStatus(200).bodyText().isEqualTo("[]");
        assertThat(userId(asha)).isNotEqualTo(before);
    }

    /** Looks in every table with a user_id, so a table added later is checked too. */
    private String rowsOf(String userId) {
        List<String> tables = jdbc.sql("""
                                       SELECT c.table_name
                                       FROM information_schema.columns c
                                       JOIN information_schema.tables t USING (table_schema, table_name)
                                       WHERE c.table_schema = 'public' AND c.column_name = 'user_id'
                                         AND t.table_type = 'BASE TABLE'
                                       ORDER BY c.table_name
                                       """).query(String.class).list();
        assertThat(tables).contains("app_user", "client", "invoice", "message", "payment", "reply", "timeline_event");

        return String.join(", ", tables.stream()
            .map(table -> table + "=" + jdbc.sql("SELECT count(*) FROM " + table + " WHERE user_id = :userId")
                .param("userId", UUID.fromString(userId)).query(Integer.class).single())
            .toList());
    }

    private void saveOneOfEverything(String user, String client) {
        String clientId = read(post(user, "/api/v1/clients", "{\"name\": \"%s\"}".formatted(client)), "$.clientId");
        String invoice = "/api/v1/invoices/" + addInvoice(user, clientId, "Website");
        post(user, invoice + "/payments", "{\"amountPaise\": 40, \"paidOn\": \"2026-01-05\"}");
        post(user, invoice + "/messages", "{\"tone\": \"firm\", \"body\": \"Hi %s\"}".formatted(client));
        post(user, invoice + "/replies", """
            {"type": "PROMISE", "body": "Soon, %s", "promisedOn": "%s"}
            """.formatted(client, PROMISED_ON));
    }

    private String addInvoice(String user, String clientId, String work) {
        return read(post(user, "/api/v1/invoices", """
            {"clientId": "%s", "work": "%s", "amountPaise": 100, "dueDate": "2020-01-10"}
            """.formatted(clientId, work)), "$.invoiceId");
    }

    private String clientId(String user) {
        return read(mvc.get().uri("/api/v1/clients").with(signedInAs(user)).exchange(), "$[0].clientId");
    }

    private String userId(String user) {
        return read(mvc.get().uri("/api/v1/me").with(signedInAs(user)).exchange(), "$.userId");
    }

    private MvcTestResult deleteAccount(String user) {
        return mvc.delete().uri("/api/v1/me").with(signedInAs(user)).exchange();
    }

    private MvcTestResult post(String user, String address, String json) {
        MvcTestResult result = mvc.post().uri(address).with(signedInAs(user))
            .header("Idempotency-Key", UUID.randomUUID())
            .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
        assertThat(result).hasStatus(201);
        return result;
    }

    private static String read(MvcTestResult result, String path) {
        return JsonPath.read(new String(result.getResponse().getContentAsByteArray(), UTF_8), path);
    }
}
