package io.github.baakiai.baaki.message;

import static io.github.baakiai.baaki.TestUsers.signedInAs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.jayway.jsonpath.JsonPath;
import io.github.baakiai.baaki.TestDatabase;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** The words of messages and replies, as part of an invoice's history. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
@ExtendWith(OutputCaptureExtension.class)
class ConversationTests {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcClient jdbc;

    @MockitoBean
    Clock clock;

    String asha;
    String website;

    @BeforeEach
    void ashaHasALateInvoice() throws Exception {
        when(clock.instant()).thenReturn(Instant.parse("2027-01-16T10:00:00Z"));
        asha = "talk-asha-" + UUID.randomUUID();
        String bluepeak = read(post("/clients", "{\"name\": \"Bluepeak\"}"), "$.clientId");
        website = "/invoices/" + read(post("/invoices", """
            {"clientId": "%s", "work": "Website design", "amountPaise": 4500000, "dueDate": "2027-01-10"}
            """.formatted(bluepeak)), "$.invoiceId");
    }

    @Test
    void theHistoryShowsWhatEachSaid() {
        remind("Hi Rohan,\\nany news? 🙂");
        reply("PROMISE", "Paying on the 20th", "\"2027-01-20\"");
        reply("OTHER", "Which account?", "null");
        post(website + "/payments", "{\"amountPaise\": 100, \"paidOn\": \"2027-01-16\"}");

        assertHistory("""
            [{"type": "CREATED", "text": null, "promisedOn": null},
             {"type": "REMINDER_SENT", "text": "Hi Rohan,\\nany news? 🙂", "promisedOn": null},
             {"type": "CLIENT_PROMISED", "text": "Paying on the 20th", "promisedOn": "2027-01-20"},
             {"type": "CLIENT_REPLIED", "text": "Which account?", "promisedOn": null},
             {"type": "PART_PAID", "text": null, "promisedOn": null}]
            """);
    }

    @Test
    void messagesSavedBeforeTheyWereLinkedGetTheirWordsBack() throws Exception {
        remind("First");
        remind("Second");
        reply("SAYS_PAID", "Already paid", "null");
        // How they were saved before version 11
        jdbc.sql("UPDATE message SET message_id = gen_random_uuid()").update();
        jdbc.sql("UPDATE reply SET reply_id = gen_random_uuid()").update();
        assertHistory("[{\"text\": null}, {\"text\": null}, {\"text\": null}, {\"text\": null}]");

        jdbc.sql(new ClassPathResource("db/migration/V11__link_messages_to_history.sql")
            .getContentAsString(StandardCharsets.UTF_8)).update();

        assertHistory("[{\"text\": null}, {\"text\": \"First\"}, {\"text\": \"Second\"}, {\"text\": \"Already paid\"}]");
    }

    @Test
    void theWordsNeverReachTheLogs(CapturedOutput logs) {
        remind("Secret reminder");
        reply("OTHER", "Secret answer", "null");
        open(asha);

        assertThat(logs).contains("Follow-up recorded").doesNotContain("Secret");
    }

    @Test
    void someoneElseCannotReadThem() {
        remind("Private");

        assertThat(open("talk-ravi")).hasStatus(404).bodyText().doesNotContain("Private");
    }

    private void assertHistory(String expected) {
        assertThat(open(asha)).hasStatus(200).bodyJson().isLenientlyEqualTo("{\"history\": " + expected + "}");
    }

    private void remind(String text) {
        assertThat(post(website + "/messages", "{\"tone\": \"gentle\", \"body\": \"%s\"}".formatted(text)))
            .hasStatus(201);
    }

    private void reply(String type, String text, String promisedOn) {
        assertThat(post(website + "/replies", """
            {"type": "%s", "body": "%s", "promisedOn": %s}
            """.formatted(type, text, promisedOn))).hasStatus(201);
    }

    private MvcTestResult open(String user) {
        return mvc.get().uri("/api/v1" + website).with(signedInAs(user)).exchange();
    }

    private MvcTestResult post(String address, String json) {
        return mvc.post().uri("/api/v1" + address).with(signedInAs(asha)).header("Idempotency-Key", UUID.randomUUID())
            .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private static String read(MvcTestResult result, String wanted) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), wanted);
    }
}
