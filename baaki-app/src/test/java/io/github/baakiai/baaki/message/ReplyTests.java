package io.github.baakiai.baaki.message;

import static io.github.baakiai.baaki.TestUsers.signedInAs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import com.jayway.jsonpath.JsonPath;
import io.github.baakiai.baaki.TestDatabase;
import io.github.baakiai.baaki.invoice.InvoiceService;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class ReplyTests {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcClient jdbc;

    @MockitoBean
    Clock clock;

    @MockitoSpyBean
    InvoiceService invoices;

    String bluepeak;
    String website;

    @BeforeEach
    void ashaHasALateInvoice() throws Exception {
        // 1:30 in the morning of the 16th in India, but still the 15th in UTC
        when(clock.instant()).thenReturn(Instant.parse("2027-01-15T20:00:00Z"));
        bluepeak = read(post("r-asha", "/api/v1/clients", UUID.randomUUID(), "{\"name\": \"Bluepeak\"}"), "$.clientId");
        website = addInvoice("2027-01-10");
    }

    @ParameterizedTest
    @CsvSource({
        "PROMISE, '\"2027-01-20\"', 2027-01-21, CLIENT_PROMISED",
        "PROMISE, '\"2027-01-16\"', 2027-01-17, CLIENT_PROMISED",
        "PROBLEM, null, 2027-01-23, CLIENT_REPORTED_PROBLEM",
        "SAYS_PAID, null, 2027-01-16, CLIENT_SAYS_PAID",
        "OTHER, null, 2027-01-16, CLIENT_REPLIED",
    })
    void savesTheReplyAndDecidesWhenToCheckAgain(String type, String promisedOn, String nextCheckOn, String event) {
        assertThat(reply("r-asha", website, UUID.randomUUID(), json(type, "Hello", promisedOn))).hasStatus(201)
            .bodyJson().extractingPath("$.invoice.status").isEqualTo("UNPAID");

        assertSaved(website, nextCheckOn, 2, "CREATED", event);
        assertThat(savedReplies()).containsExactly(type + ": Hello");
    }

    @Test
    void aPromiseIsNotCheckedBeforeTheInvoiceIsLate() throws Exception {
        String logo = addInvoice("2027-01-30");

        reply("r-asha", logo, UUID.randomUUID(), json("PROMISE", "On the 20th", "\"2027-01-20\""));

        assertSaved(logo, "2027-01-31", 2, "CREATED", "CLIENT_PROMISED");
    }

    @Test
    void aRepeatedRequestSavesOneReply() {
        UUID key = UUID.randomUUID();
        String promise = json("PROMISE", "On the 20th", "\"2027-01-20\"");
        String problem = json("PROBLEM", "Wrong price", "null");
        UUID problemKey = UUID.randomUUID();

        assertThat(reply("r-asha", website, key, promise)).hasStatus(201);
        assertThat(reply("r-asha", website, key, promise)).hasStatus(201);
        assertThat(reply("r-asha", website, problemKey, problem)).hasStatus(201);
        assertThat(reply("r-asha", website, problemKey, problem)).hasStatus(201);

        assertSaved(website, "2027-01-23", 3, "CREATED", "CLIENT_PROMISED", "CLIENT_REPORTED_PROBLEM");
        assertThat(savedReplies()).hasSize(2);
    }

    @Test
    void refusesAUsedKeyWithADifferentReply() {
        UUID key = UUID.randomUUID();
        reply("r-asha", website, key, json("PROMISE", "Soon", "\"2027-01-20\""));

        assertThat(reply("r-asha", website, key, json("PROMISE", "Soon", "\"2027-01-25\""))).hasStatus(409);

        assertSaved(website, "2027-01-21", 2, "CREATED", "CLIENT_PROMISED");
    }

    @Test
    void refusesAPaidInvoiceAndSavesNothing() {
        mvc.patch().uri("/api/v1/invoices/{id}", website).with(signedInAs("r-asha"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"PAID\", \"version\": 1}").exchange();

        assertThat(reply("r-asha", website, UUID.randomUUID(), json("OTHER", "Hello", "null"))).hasStatus(409);

        assertThat(savedReplies()).isEmpty();
    }

    @Test
    void savesNothingIfTheInvoiceCannotBeUpdated() {
        doThrow(new IllegalStateException("update failed")).when(invoices).recordFollowUp(any(), any(), any(), any(), any());

        assertThat(reply("r-asha", website, UUID.randomUUID(), json("OTHER", "Hello", "null"))).hasStatus(500);

        assertThat(savedReplies()).isEmpty();
    }

    @Test
    void someoneElsesInvoiceIsNotFound() {
        assertThat(reply("r-ravi", website, UUID.randomUUID(), json("OTHER", "Hello", "null"))).hasStatus(404);

        assertThat(savedReplies()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
        "OTHER, ' ', null, body",
        "PROMISE, Soon, null, promisedOn",
        "PROMISE, Soon, '\"2027-01-15\"', promisedOn",
        "PROMISE, Soon, '\"2028-01-17\"', promisedOn",
        "PROBLEM, Wrong, '\"2027-01-20\"', promisedOn",
    })
    void refusesAWrongValueAndNamesTheField(String type, String body, String promisedOn, String wrongField) {
        MvcTestResult result = reply("r-asha", website, UUID.randomUUID(), json(type, body, promisedOn));

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors").asMap().containsOnlyKeys(wrongField);
        assertThat(savedReplies()).isEmpty();
    }

    @Test
    void refusesAnUnknownType() {
        assertThat(reply("r-asha", website, UUID.randomUUID(), json("MAYBE", "Hello", "null"))).hasStatus(400);
    }

    private static String json(String type, String body, String promisedOn) {
        return "{\"type\": \"%s\", \"body\": \"%s\", \"promisedOn\": %s}".formatted(type, body, promisedOn);
    }

    private void assertSaved(String invoiceId, String nextCheckOn, int version, String... history) {
        assertThat(mvc.get().uri("/api/v1/invoices/{id}", invoiceId).with(signedInAs("r-asha")).exchange())
            .bodyJson().isLenientlyEqualTo("""
                {"invoice": {"nextCheckOn": "%s", "version": %d}}
                """.formatted(nextCheckOn, version))
            .extractingPath("$.history[*].type").asArray().containsExactly((Object[]) history);
    }

    private List<String> savedReplies() {
        return jdbc.sql("SELECT type || ': ' || body FROM reply WHERE invoice_id = :id")
            .param("id", UUID.fromString(website)).query(String.class).list();
    }

    private String addInvoice(String dueDate) throws Exception {
        return read(post("r-asha", "/api/v1/invoices", UUID.randomUUID(), """
            {"clientId": "%s", "work": "Website design", "amountPaise": 4500000, "dueDate": "%s"}
            """.formatted(bluepeak, dueDate)), "$.invoiceId");
    }

    private MvcTestResult reply(String user, String invoiceId, UUID key, String json) {
        return post(user, "/api/v1/invoices/" + invoiceId + "/replies", key, json);
    }

    private MvcTestResult post(String user, String address, UUID key, String json) {
        return mvc.post().uri(address).with(signedInAs(user)).header("Idempotency-Key", key)
            .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private static String read(MvcTestResult result, String wanted) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), wanted);
    }
}
