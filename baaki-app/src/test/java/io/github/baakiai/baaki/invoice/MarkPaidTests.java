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
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class MarkPaidTests {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    Clock clock;

    @MockitoSpyBean
    TimelineRepository timeline;

    String website;

    @BeforeEach
    void ashaHasAnInvoice() throws Exception {
        // 1:30 in the morning of the 16th in India, but still the 15th in UTC
        when(clock.instant()).thenReturn(Instant.parse("2027-01-15T20:00:00Z"));
        String bluepeak = post("/api/v1/clients", "{\"name\": \"Bluepeak\"}", "$.clientId");
        website = post("/api/v1/invoices", """
            {"clientId": "%s", "work": "Website design", "amountPaise": 4500000, "dueDate": "2027-01-10"}
            """.formatted(bluepeak), "$.invoiceId");
    }

    @Test
    void marksAsPaidWithTodaysDateInIndia() {
        assertThat(change("p-asha", "PAID", 1)).hasStatus(200);

        assertSaved("PAID", "\"2027-01-16\"", 2, "CREATED", "PAID");
    }

    @Test
    void undoesIt() {
        change("p-asha", "PAID", 1);

        assertThat(change("p-asha", "UNPAID", 2)).hasStatus(200);

        assertSaved("UNPAID", "null", 3, "CREATED", "PAID", "REOPENED");
    }

    @Test
    void refusesAnOutOfDateVersion() {
        change("p-asha", "PAID", 1);

        assertThat(change("p-asha", "UNPAID", 1)).hasStatus(409);
        assertThat(change("p-asha", "PAID", 1)).hasStatus(409);

        assertSaved("PAID", "\"2027-01-16\"", 2, "CREATED", "PAID");
    }

    @Test
    void onlyOneOfManyChangesAtTheSameMomentWins() throws Exception {
        Callable<Integer> tap = () -> change("p-asha", "PAID", 1).getResponse().getStatus();
        List<Integer> statuses = new ArrayList<>();

        try (var threads = Executors.newFixedThreadPool(8)) {
            for (var status : threads.invokeAll(Collections.nCopies(8, tap))) {
                statuses.add(status.get());
            }
        }

        assertThat(statuses).containsOnly(200, 409).containsOnlyOnce(200);
        assertSaved("PAID", "\"2027-01-16\"", 2, "CREATED", "PAID");
    }

    @Test
    void settingTheSameStatusChangesNothing() {
        assertThat(change("p-asha", "UNPAID", 1)).hasStatus(200);

        assertSaved("UNPAID", "null", 1, "CREATED");
    }

    @Test
    void staysUnpaidIfTheHistoryFails() {
        doThrow(new IllegalStateException("history failed")).when(timeline).add(any(), any(), eq(EventType.PAID));

        assertThat(change("p-asha", "PAID", 1)).hasStatus(500);

        assertSaved("UNPAID", "null", 1, "CREATED");
    }

    @Test
    void someoneElsesInvoiceIsNotFound() {
        assertThat(change("p-ravi", "PAID", 1)).hasStatus(404);

        assertSaved("UNPAID", "null", 1, "CREATED");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"status\": \"PAID\"}", "{\"version\": 1}", "{\"status\": \"LATE\", \"version\": 1}"})
    void refusesAMissingOrUnknownValue(String json) {
        assertThat(patch("p-asha", json)).hasStatus(400);
    }

    private void assertSaved(String status, String paidOn, int version, String... history) {
        assertThat(mvc.get().uri("/api/v1/invoices/{id}", website).with(signedInAs("p-asha")).exchange())
            .bodyJson().isLenientlyEqualTo("""
                {"invoice": {"status": "%s", "paidOn": %s, "version": %d}}
                """.formatted(status, paidOn, version))
            .extractingPath("$.history[*].type").asArray().containsExactly((Object[]) history);
    }

    private MvcTestResult change(String user, String status, int version) {
        return patch(user, "{\"status\": \"%s\", \"version\": %d}".formatted(status, version));
    }

    private MvcTestResult patch(String user, String json) {
        return mvc.patch().uri("/api/v1/invoices/{id}", website).with(signedInAs(user))
            .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private String post(String address, String json, String wanted) throws Exception {
        return JsonPath.read(mvc.post().uri(address).with(signedInAs("p-asha"))
            .header("Idempotency-Key", UUID.randomUUID())
            .contentType(MediaType.APPLICATION_JSON).content(json)
            .exchange().getResponse().getContentAsString(), wanted);
    }
}
