package io.github.baakiai.baaki.invoice;

import static io.github.baakiai.baaki.TestUsers.signedInAs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import com.jayway.jsonpath.JsonPath;
import io.github.baakiai.baaki.TestDatabase;
import java.util.Collections;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class AddInvoiceTests {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcClient jdbc;

    @MockitoSpyBean
    TimelineRepository timeline;

    /** A new client for each test, so counting its invoices counts only this test's. */
    String bluepeak;

    @BeforeEach
    void ashaHasAClient() throws Exception {
        bluepeak = JsonPath.read(mvc.post().uri("/api/v1/clients").with(signedInAs("i-asha"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Bluepeak\"}")
            .exchange().getResponse().getContentAsString(), "$.clientId");
    }

    @Test
    void addsAnUnpaidInvoiceAndItsFirstHistoryLine() {
        MvcTestResult result = add("i-asha", UUID.randomUUID(), websiteFor("4500000"));

        assertThat(result).hasStatus(201).bodyJson().isLenientlyEqualTo("""
            {"clientId": "%s", "work": "Website design", "amountPaise": 4500000,
             "dueDate": "2027-01-10", "status": "UNPAID", "version": 1}
            """.formatted(bluepeak));
        assertThat(savedInvoices()).isEqualTo(1);
        assertThat(savedEvents()).isEqualTo(1);
    }

    @Test
    void firstNeedsAttentionTheDayAfterItIsDue() {
        MvcTestResult result = add("i-asha", UUID.randomUUID(), json("Logo", "100", "\"2026-12-31\""));

        assertThat(result).bodyJson().extractingPath("$.nextCheckOn").isEqualTo("2027-01-01");
    }

    @Test
    void aRepeatedRequestSavesOneInvoice() throws Exception {
        UUID key = UUID.randomUUID();

        MvcTestResult first = add("i-asha", key, websiteFor("4500000"));
        MvcTestResult second = add("i-asha", key, websiteFor("4500000"));

        assertThat(second).hasStatus(201);
        assertThat(second.getResponse().getContentAsString()).isEqualTo(first.getResponse().getContentAsString());
        assertThat(savedInvoices()).isEqualTo(1);
        assertThat(savedEvents()).isEqualTo(1);
    }

    @Test
    void requestsAtTheSameMomentSaveOneInvoice() throws Exception {
        UUID key = UUID.randomUUID();
        Callable<Integer> tap = () -> add("i-asha", key, websiteFor("4500000")).getResponse().getStatus();

        try (var threads = Executors.newFixedThreadPool(8)) {
            for (var status : threads.invokeAll(Collections.nCopies(8, tap))) {
                assertThat(status.get()).isEqualTo(201);
            }
        }
        assertThat(savedInvoices()).isEqualTo(1);
        assertThat(savedEvents()).isEqualTo(1);
    }

    @Test
    void theSameDetailsWithANewKeyAreASecondInvoice() {
        add("i-asha", UUID.randomUUID(), websiteFor("4500000"));
        add("i-asha", UUID.randomUUID(), websiteFor("4500000"));

        assertThat(savedInvoices()).isEqualTo(2);
    }

    @Test
    void refusesAUsedKeyWithDifferentDetails() {
        UUID key = UUID.randomUUID();
        add("i-asha", key, websiteFor("4500000"));

        assertThat(add("i-asha", key, websiteFor("5000000"))).hasStatus(409);

        assertThat(savedInvoices()).isEqualTo(1);
    }

    @Test
    void savesNothingIfTheHistoryFails() {
        doThrow(new IllegalStateException("history failed")).when(timeline).add(any(), any(), any());

        assertThat(add("i-asha", UUID.randomUUID(), websiteFor("4500000"))).hasStatus(500);

        assertThat(savedInvoices()).isZero();
    }

    @Test
    void refusesSomeoneElsesClient() {
        assertThat(add("i-ravi", UUID.randomUUID(), websiteFor("4500000"))).hasStatus(404);

        assertThat(savedInvoices()).isZero();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "' '     | 100          | \"2027-01-10\" | work",
        "Website | 0            | \"2027-01-10\" | amountPaise",
        "Website | -100         | \"2027-01-10\" | amountPaise",
        "Website | 100000000001 | \"2027-01-10\" | amountPaise",
        "Website | null         | \"2027-01-10\" | amountPaise",
        "Website | 100          | null           | dueDate",
    })
    void refusesAWrongValueAndNamesTheField(String work, String amount, String dueDate, String wrongField) {
        MvcTestResult result = add("i-asha", UUID.randomUUID(), json(work, amount, dueDate));

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors").asMap().containsOnlyKeys(wrongField);
    }

    @Test
    void refusesPartOfAPaisaInsteadOfRoundingIt() {
        assertThat(add("i-asha", UUID.randomUUID(), websiteFor("99.5"))).hasStatus(400);

        assertThat(savedInvoices()).isZero();
    }

    @Test
    void refusesARequestWithoutAKey() {
        assertThat(mvc.post().uri("/api/v1/invoices").with(signedInAs("i-asha"))
            .contentType(MediaType.APPLICATION_JSON).content(websiteFor("4500000"))).hasStatus(400);
    }

    private MvcTestResult add(String user, UUID key, String json) {
        return mvc.post().uri("/api/v1/invoices").with(signedInAs(user)).header("Idempotency-Key", key)
            .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private String websiteFor(String amountPaise) {
        return json("Website design", amountPaise, "\"2027-01-10\"");
    }

    private String json(String work, String amountPaise, String dueDate) {
        return """
            {"clientId": "%s", "work": "%s", "amountPaise": %s, "dueDate": %s}
            """.formatted(bluepeak, work, amountPaise, dueDate);
    }

    private int savedInvoices() {
        return count("SELECT count(*) FROM invoice WHERE client_id = :client");
    }

    private int savedEvents() {
        return count("SELECT count(*) FROM timeline_event JOIN invoice USING (user_id, invoice_id) WHERE client_id = :client");
    }

    private int count(String sql) {
        return jdbc.sql(sql).param("client", UUID.fromString(bluepeak)).query(Integer.class).single();
    }
}
