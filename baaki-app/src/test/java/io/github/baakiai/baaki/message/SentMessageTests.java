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
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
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
class SentMessageTests {

    private static final String REMINDER = "{\"tone\": \"gentle\", \"body\": \"Hi Rohan, any news?\"}";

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
        bluepeak = read(post("m-asha", "/api/v1/clients", UUID.randomUUID(), "{\"name\": \"Bluepeak\"}"), "$.clientId");
        website = addInvoice("2027-01-10");
    }

    @Test
    void savesTheMessageAndChecksAgainInThreeDays() {
        assertThat(send("m-asha", website, UUID.randomUUID(), REMINDER)).hasStatus(201);

        assertSaved(website, "2027-01-19", 2, "CREATED", "REMINDER_SENT");
        assertThat(savedMessages()).containsExactly("gentle: Hi Rohan, any news?");
    }

    @Test
    void neverChecksBeforeTheInvoiceIsLate() throws Exception {
        String logo = addInvoice("2027-01-30");

        send("m-asha", logo, UUID.randomUUID(), REMINDER);

        assertSaved(logo, "2027-01-31", 2, "CREATED", "REMINDER_SENT");
    }

    @Test
    void repeatedRequestsAtTheSameMomentSaveOneMessage() throws Exception {
        UUID key = UUID.randomUUID();
        Callable<Integer> tap = () -> send("m-asha", website, key, REMINDER).getResponse().getStatus();

        try (var threads = Executors.newFixedThreadPool(8)) {
            for (var status : threads.invokeAll(Collections.nCopies(8, tap))) {
                assertThat(status.get()).isEqualTo(201);
            }
        }

        assertSaved(website, "2027-01-19", 2, "CREATED", "REMINDER_SENT");
        assertThat(savedMessages()).hasSize(1);
    }

    @Test
    void refusesAUsedKeyWithADifferentMessage() {
        UUID key = UUID.randomUUID();
        send("m-asha", website, key, REMINDER);

        assertThat(send("m-asha", website, key, REMINDER.replace("news", "update"))).hasStatus(409);

        assertThat(savedMessages()).containsExactly("gentle: Hi Rohan, any news?");
    }

    @Test
    void refusesAPaidInvoiceAndSavesNothing() {
        mvc.patch().uri("/api/v1/invoices/{id}", website).with(signedInAs("m-asha"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"PAID\", \"version\": 1}").exchange();

        assertThat(send("m-asha", website, UUID.randomUUID(), REMINDER)).hasStatus(409);

        assertSaved(website, "2027-01-11", 2, "CREATED", "PAID");
        assertThat(savedMessages()).isEmpty();
    }

    @Test
    void savesNothingIfTheInvoiceCannotBeUpdated() {
        doThrow(new IllegalStateException("update failed")).when(invoices).recordFollowUp(any(), any(), any(), any(), any());

        assertThat(send("m-asha", website, UUID.randomUUID(), REMINDER)).hasStatus(500);

        assertThat(savedMessages()).isEmpty();
    }

    @Test
    void someoneElsesInvoiceIsNotFound() {
        assertThat(send("m-ravi", website, UUID.randomUUID(), REMINDER)).hasStatus(404);

        assertThat(savedMessages()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"angry, Hi, tone", "gentle, ' ', body"})
    void refusesAWrongValueAndNamesTheField(String tone, String body, String wrongField) {
        assertRefused(tone, body, wrongField);
    }

    @Test
    void refusesAMessageThatIsTooLong() {
        assertRefused("gentle", "a".repeat(2001), "body");
    }

    private void assertRefused(String tone, String body, String wrongField) {
        MvcTestResult result = send("m-asha", website, UUID.randomUUID(),
            "{\"tone\": \"%s\", \"body\": \"%s\"}".formatted(tone, body));

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors").asMap().containsOnlyKeys(wrongField);
    }

    private void assertSaved(String invoiceId, String nextCheckOn, int version, String... history) {
        assertThat(mvc.get().uri("/api/v1/invoices/{id}", invoiceId).with(signedInAs("m-asha")).exchange())
            .bodyJson().isLenientlyEqualTo("""
                {"invoice": {"nextCheckOn": "%s", "version": %d}}
                """.formatted(nextCheckOn, version))
            .extractingPath("$.history[*].type").asArray().containsExactly((Object[]) history);
    }

    private List<String> savedMessages() {
        return jdbc.sql("SELECT tone || ': ' || body FROM message WHERE invoice_id = :id")
            .param("id", UUID.fromString(website)).query(String.class).list();
    }

    private String addInvoice(String dueDate) throws Exception {
        return read(post("m-asha", "/api/v1/invoices", UUID.randomUUID(), """
            {"clientId": "%s", "work": "Website design", "amountPaise": 4500000, "dueDate": "%s"}
            """.formatted(bluepeak, dueDate)), "$.invoiceId");
    }

    private MvcTestResult send(String user, String invoiceId, UUID key, String json) {
        return post(user, "/api/v1/invoices/" + invoiceId + "/messages", key, json);
    }

    private MvcTestResult post(String user, String address, UUID key, String json) {
        return mvc.post().uri(address).with(signedInAs(user)).header("Idempotency-Key", key)
            .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private static String read(MvcTestResult result, String wanted) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), wanted);
    }
}
