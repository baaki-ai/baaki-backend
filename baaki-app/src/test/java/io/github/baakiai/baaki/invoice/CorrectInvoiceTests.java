package io.github.baakiai.baaki.invoice;

import static io.github.baakiai.baaki.TestUsers.signedInAs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import com.jayway.jsonpath.JsonPath;
import io.github.baakiai.baaki.TestDatabase;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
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
class CorrectInvoiceTests {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcClient jdbc;

    @MockitoBean
    Clock clock;

    @MockitoSpyBean
    TimelineRepository timeline;

    String asha;
    String website;

    @BeforeEach
    void ashaHasALateInvoice() throws Exception {
        // 1:30 in the morning of the 16th in India, but still the 15th in UTC
        when(clock.instant()).thenReturn(Instant.parse("2027-01-15T20:00:00Z"));
        asha = "c-asha-" + UUID.randomUUID();
        String bluepeak = read(post("/api/v1/clients", "{\"name\": \"Bluepeak\"}"), "$.clientId");
        website = read(post("/api/v1/invoices", """
            {"clientId": "%s", "work": "Website design", "amountPaise": 4500000, "dueDate": "2027-01-10"}
            """.formatted(bluepeak)), "$.invoiceId");
    }

    @Test
    void savesTheRightDetails() {
        assertThat(correct(asha, "Logo design", 5000000, "2027-01-12", 1)).hasStatus(200);

        assertSaved("Logo design", 5000000, "2027-01-12", "2027-01-13", 2, "CREATED", "CORRECTED");
    }

    @Test
    void savingWithoutAChangeIsNotInTheHistory() {
        assertThat(correct(asha, "Website design", 4500000, "2027-01-10", 1)).hasStatus(200);

        assertSaved("Website design", 4500000, "2027-01-10", "2027-01-11", 1, "CREATED");
    }

    @Test
    void aRepeatedRequestCorrectsItOnce() {
        correct(asha, "Website design", 5000000, "2027-01-10", 1);

        assertThat(correct(asha, "Website design", 5000000, "2027-01-10", 1)).hasStatus(200);

        assertSaved("Website design", 5000000, "2027-01-10", "2027-01-11", 2, "CREATED", "CORRECTED");
    }

    @Test
    void refusesACorrectionBasedOnOldDetails() {
        correct(asha, "Website design", 5000000, "2027-01-10", 1);

        assertThat(correct(asha, "Website design", 6000000, "2027-01-10", 1)).hasStatus(409);

        assertSaved("Website design", 5000000, "2027-01-10", "2027-01-11", 2, "CREATED", "CORRECTED");
    }

    @Test
    void onlyOneOfTwoCorrectionsAtTheSameMomentIsSaved() throws Exception {
        List<Callable<Integer>> corrections = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            long amount = 1000000L * i;
            corrections.add(() -> correct(asha, "Website design", amount, "2027-01-10", 1).getResponse().getStatus());
        }

        List<Integer> statuses = new ArrayList<>();
        try (var threads = Executors.newFixedThreadPool(8)) {
            for (var status : threads.invokeAll(corrections)) {
                statuses.add(status.get());
            }
        }

        assertThat(statuses).containsOnly(200, 409).containsOnlyOnce(200);
    }

    @Test
    void refusesAPaidInvoice() {
        markPaid();

        assertThat(correct(asha, "Website design", 5000000, "2027-01-10", 2)).hasStatus(409);

        assertSaved("Website design", 4500000, "2027-01-10", "2027-01-11", 2, "CREATED", "PAID");
    }

    @Test
    void savesNothingIfTheHistoryCannotBeSaved() {
        doThrow(new IllegalStateException("history failed")).when(timeline).add(any(), any(), eq(EventType.CORRECTED));

        assertThat(correct(asha, "Website design", 5000000, "2027-01-10", 1)).hasStatus(500);

        assertSaved("Website design", 4500000, "2027-01-10", "2027-01-11", 1, "CREATED");
    }

    @Test
    void keepsTheDayTheUserIsWaitingFor() {
        reply("PROMISE", "\"2027-01-25\"");

        correct(asha, "Website design", 4500000, "2027-01-12", 2);

        assertSaved("Website design", 4500000, "2027-01-12", "2027-01-26", 3,
            "CREATED", "CLIENT_PROMISED", "CORRECTED");
    }

    @Test
    void neverChecksBeforeTheCorrectDueDateHasPassed() {
        reply("PROMISE", "\"2027-01-25\"");

        correct(asha, "Website design", 4500000, "2027-02-10", 2);

        assertSaved("Website design", 4500000, "2027-02-10", "2027-02-11", 3,
            "CREATED", "CLIENT_PROMISED", "CORRECTED");
    }

    @Test
    void todayStillSaysWhatToDoNext() {
        reply("SAYS_PAID", "null");

        correct(asha, "Website design", 5000000, "2027-01-10", 2);

        assertThat(mvc.get().uri("/api/v1/today").with(signedInAs(asha)).exchange()).bodyJson()
            .extractingPath("$..lastEvent").asArray().containsExactly("CLIENT_SAYS_PAID");
    }

    @ParameterizedTest
    @CsvSource({"' ', 100, 2027-01-10, work", "Logo, 0, 2027-01-10, amountPaise",
        "Logo, 100000000001, 2027-01-10, amountPaise"})
    void refusesAWrongValueAndNamesTheField(String work, long amount, String dueDate, String wrongField) {
        MvcTestResult result = correct(asha, work, amount, dueDate, 1);

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors").asMap().containsOnlyKeys(wrongField);
    }

    @Test
    void refusesMissingDetails() {
        MvcTestResult result = put(asha, "{}");

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors").asMap()
            .containsOnlyKeys("work", "amountPaise", "dueDate", "version");
    }

    @Test
    void deletesTheInvoiceAndEverythingSavedAboutIt() {
        post("/api/v1/invoices/" + website + "/messages", "{\"tone\": \"gentle\", \"body\": \"Any news?\"}");
        reply("OTHER", "null");
        assertThat(savedRows()).isEqualTo(6);

        assertThat(delete(asha)).hasStatus(204);

        assertThat(savedRows()).isZero();
        assertThat(delete(asha)).hasStatus(404);
    }

    @Test
    void deletesAPaidInvoice() {
        markPaid();

        assertThat(delete(asha)).hasStatus(204);
    }

    @Test
    void someoneElsesInvoiceIsNotFound() {
        assertThat(correct("c-ravi", "Mine now", 100, "2027-01-10", 1)).hasStatus(404);
        assertThat(delete("c-ravi")).hasStatus(404);

        assertSaved("Website design", 4500000, "2027-01-10", "2027-01-11", 1, "CREATED");
    }

    private void assertSaved(
        String work, long amount, String dueDate, String nextCheckOn, int version, String... history) {
        assertThat(mvc.get().uri("/api/v1/invoices/{id}", website).with(signedInAs(asha)).exchange())
            .bodyJson().isLenientlyEqualTo("""
                {"invoice": {"work": "%s", "amountPaise": %d, "dueDate": "%s", "nextCheckOn": "%s", "version": %d}}
                """.formatted(work, amount, dueDate, nextCheckOn, version))
            .extractingPath("$.history[*].type").asArray().containsExactly((Object[]) history);
    }

    private long savedRows() {
        return jdbc.sql("""
                        SELECT (SELECT count(*) FROM invoice WHERE invoice_id = :id)
                             + (SELECT count(*) FROM timeline_event WHERE invoice_id = :id)
                             + (SELECT count(*) FROM message WHERE invoice_id = :id)
                             + (SELECT count(*) FROM reply WHERE invoice_id = :id)
                        """)
            .param("id", UUID.fromString(website)).query(Long.class).single();
    }

    private MvcTestResult correct(String user, String work, long amount, String dueDate, int version) {
        return put(user, """
            {"work": "%s", "amountPaise": %d, "dueDate": "%s", "version": %d}
            """.formatted(work, amount, dueDate, version));
    }

    private MvcTestResult put(String user, String json) {
        return mvc.put().uri("/api/v1/invoices/{id}", website).with(signedInAs(user))
            .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private MvcTestResult delete(String user) {
        return mvc.delete().uri("/api/v1/invoices/{id}", website).with(signedInAs(user)).exchange();
    }

    private void markPaid() {
        assertThat(mvc.patch().uri("/api/v1/invoices/{id}", website).with(signedInAs(asha))
            .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"PAID\", \"version\": 1}").exchange())
            .hasStatus(200);
    }

    private void reply(String type, String promisedOn) {
        assertThat(post("/api/v1/invoices/" + website + "/replies", """
            {"type": "%s", "body": "ok", "promisedOn": %s}
            """.formatted(type, promisedOn))).hasStatus(201);
    }

    private MvcTestResult post(String address, String json) {
        return mvc.post().uri(address).with(signedInAs(asha)).header("Idempotency-Key", UUID.randomUUID())
            .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private static String read(MvcTestResult result, String wanted) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), wanted);
    }
}
