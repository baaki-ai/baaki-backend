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
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** The invoice is for 45,000 rupees, and it is the 16th of January in India. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class PaymentTests {

    @Autowired
    MockMvcTester mvc;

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
        asha = "pay-asha-" + UUID.randomUUID();
        String bluepeak = read(send(asha, HttpMethod.POST, "/clients", "{\"name\": \"Bluepeak\"}"), "$.clientId");
        website = "/invoices/" + read(send(asha, HttpMethod.POST, "/invoices", """
            {"clientId": "%s", "work": "Website design", "amountPaise": 4500000, "dueDate": "2027-01-10"}
            """.formatted(bluepeak)), "$.invoiceId");
    }

    @Test
    void aPartPaymentLeavesTheRestOwed() {
        assertThat(pay(2000000, "2027-01-14")).hasStatus(201);

        assertInvoice("UNPAID", 2500000, "null", "2027-01-21", 2, "CREATED", "PART_PAID");
        assertThat(get(website)).bodyJson().isLenientlyEqualTo("""
            {"payments": [{"amountPaise": 2000000, "paidOn": "2027-01-14"}]}
            """);
    }

    @Test
    void theLastPaymentClosesTheInvoice() {
        pay(2000000, "2027-01-14");

        // Added second, but it arrived first
        assertThat(pay(2500000, "2027-01-12")).hasStatus(201);

        assertInvoice("PAID", 0, "\"2027-01-14\"", "2027-01-21", 3, "CREATED", "PART_PAID", "PAID");
        assertThat(get(website)).bodyJson().extractingPath("$.payments[*].paidOn").asArray()
            .containsExactly("2027-01-12", "2027-01-14");
    }

    @Test
    void everyTotalCountsOnlyWhatIsStillOwed() {
        pay(2000000, "2027-01-01");

        assertThat(get("/today")).bodyJson().isLenientlyEqualTo("""
            {"latePaise": 2500000,
             "invoices": [{"amountPaise": 4500000, "owedPaise": 2500000, "lastEvent": "PART_PAID"}]}
            """);
        assertThat(get("/clients")).bodyJson().isLenientlyEqualTo("[{\"unpaidPaise\": 2500000}]");
        assertThat(get("/invoices")).bodyJson().isLenientlyEqualTo("[{\"owedPaise\": 2500000}]");
    }

    @Test
    void aPartPaymentKeepsALaterPromise() {
        send(asha, HttpMethod.POST, website + "/replies",
            "{\"type\": \"PROMISE\", \"body\": \"Rest on the 30th\", \"promisedOn\": \"2027-01-30\"}");

        pay(2000000, "2027-01-16");

        assertInvoice("UNPAID", 2500000, "null", "2027-01-31", 3, "CREATED", "CLIENT_PROMISED", "PART_PAID");
    }

    @Test
    void refusesMoreThanWhatIsOwedAndSavesNothing() {
        pay(2000000, "2027-01-14");

        assertRefused(pay(2500001, "2027-01-14"), "amountPaise");

        assertInvoice("UNPAID", 2500000, "null", "2027-01-21", 2, "CREATED", "PART_PAID");
    }

    @Test
    void refusesAPaymentOnAPaidInvoice() {
        pay(4500000, "2027-01-14");

        assertThat(pay(100, "2027-01-14")).hasStatus(409);

        assertInvoice("PAID", 0, "\"2027-01-14\"", "2027-01-11", 2, "CREATED", "PAID");
    }

    @Test
    void repeatedRequestsAtTheSameMomentSaveOnePayment() throws Exception {
        UUID key = UUID.randomUUID();

        // The first one closes the invoice, and the others must still succeed
        List<Integer> statuses = atTheSameMoment(() -> pay(key, 4500000, "2027-01-14").getResponse().getStatus());

        assertThat(statuses).containsOnly(201);
        assertInvoice("PAID", 0, "\"2027-01-14\"", "2027-01-11", 2, "CREATED", "PAID");
    }

    @Test
    void differentPaymentsAtTheSameMomentNeverAddUpToTooMuch() throws Exception {
        List<Integer> statuses =
            atTheSameMoment(() -> pay(3000000, "2027-01-14").getResponse().getStatus());

        assertThat(statuses).containsOnly(201, 400).containsOnlyOnce(201);
        assertInvoice("UNPAID", 1500000, "null", "2027-01-21", 2, "CREATED", "PART_PAID");
    }

    @Test
    void refusesAUsedKeyWithADifferentPayment() {
        UUID key = UUID.randomUUID();
        pay(key, 2000000, "2027-01-14");

        assertThat(pay(key, 1000000, "2027-01-14")).hasStatus(409);
        assertThat(pay(key, 2000000, "2027-01-13")).hasStatus(409);

        assertInvoice("UNPAID", 2500000, "null", "2027-01-21", 2, "CREATED", "PART_PAID");
    }

    @Test
    void savesNothingIfTheHistoryFails() {
        doThrow(new IllegalStateException("history failed")).when(timeline).add(any(), any(), eq(EventType.PART_PAID));

        assertThat(pay(2000000, "2027-01-14")).hasStatus(500);

        assertInvoice("UNPAID", 4500000, "null", "2027-01-11", 1, "CREATED");
    }

    @Test
    void acceptsTodayInIndiaButNotTomorrow() {
        assertRefused(pay(100, "2027-01-17"), "paidOn");
        assertThat(pay(100, "2027-01-16")).hasStatus(201);
    }

    @ParameterizedTest
    @CsvSource({"0, amountPaise", "-5, amountPaise"})
    void refusesAWrongAmount(long amount, String wrongField) {
        assertRefused(pay(amount, "2027-01-14"), wrongField);
    }

    @Test
    void removingAPartPaymentBringsTheInvoiceBackToToday() throws Exception {
        String payment = read(pay(2000000, "2027-01-14"), "$.payments[0].paymentId");

        assertThat(remove(asha, payment)).hasStatus(200);

        assertInvoice("UNPAID", 4500000, "null", "2027-01-16", 3, "CREATED", "PART_PAID", "REOPENED");
        assertThat(remove(asha, payment)).hasStatus(404);
    }

    @Test
    void removingAnyPaymentOpensAClosedInvoice() throws Exception {
        String first = read(pay(2000000, "2027-01-14"), "$.payments[0].paymentId");
        pay(2500000, "2027-01-15");

        assertThat(remove(asha, first)).hasStatus(200);

        assertInvoice("UNPAID", 2000000, "null", "2027-01-21", 4, "CREATED", "PART_PAID", "PAID", "REOPENED");
    }

    @Test
    void markingAsPaidPaysTheRestAndUndoTakesOnlyThatBack() {
        pay(2000000, "2027-01-14");

        assertThat(changeStatus("PAID", 2)).hasStatus(200);
        assertThat(get(website)).bodyJson().isLenientlyEqualTo("""
            {"invoice": {"status": "PAID", "paidOn": "2027-01-16"},
             "payments": [{"amountPaise": 2000000}, {"amountPaise": 2500000, "paidOn": "2027-01-16"}]}
            """);

        assertThat(changeStatus("UNPAID", 3)).hasStatus(200);
        assertInvoice("UNPAID", 2500000, "null", "2027-01-21", 4, "CREATED", "PART_PAID", "PAID", "REOPENED");
    }

    @Test
    void anInvoiceCannotBeCorrectedToWhatWasAlreadyPaid() {
        pay(2000000, "2027-01-14");

        assertRefused(correctAmount(2000000, 2), "amountPaise");
        assertThat(correctAmount(2000001, 2)).hasStatus(200);
        assertThat(get(website)).bodyJson().extractingPath("$.invoice.owedPaise").isEqualTo(1);
    }

    @Test
    void messagesAskOnlyForTheRest() {
        send(asha, HttpMethod.PUT, "/me", "{\"name\": \"Asha\", \"signOff\": \"Thanks, Asha\", \"tone\": \"gentle\"}");
        pay(2000000, "2027-01-14");

        assertThat(get(website + "/drafts")).bodyJson().isLenientlyEqualTo("""
            {"messages": {
              "gentle": "Hello, hope you're well! Thank you for paying part of my invoice for Website design. \
            The remaining ₹25,000 was due on 10 Jan 2027. Could you let me know when to expect it?\\n\\nThanks, Asha",
              "neutral": "Hello, the remaining ₹25,000 of my invoice for Website design was due on 10 Jan 2027 \
            and is now 6 days late. Could you please pay it this week, or tell me the date you'll pay?\\n\\nThanks, Asha"}}
            """);
    }

    @Test
    void deletingAnInvoiceDeletesItsPayments() {
        pay(2000000, "2027-01-14");

        assertThat(send(asha, HttpMethod.DELETE, website, "")).hasStatus(204);
    }

    @Test
    void someoneElsesInvoiceIsNotFound() throws Exception {
        String payment = read(pay(2000000, "2027-01-14"), "$.payments[0].paymentId");

        assertThat(send("pay-ravi", HttpMethod.POST, website + "/payments",
            "{\"amountPaise\": 100, \"paidOn\": \"2027-01-14\"}")).hasStatus(404);
        assertThat(remove("pay-ravi", payment)).hasStatus(404);

        assertInvoice("UNPAID", 2500000, "null", "2027-01-21", 2, "CREATED", "PART_PAID");
    }

    private void assertInvoice(
        String status, long owedPaise, String paidOn, String nextCheckOn, int version, String... history) {
        assertThat(get(website)).bodyJson().isLenientlyEqualTo("""
            {"invoice": {"status": "%s", "owedPaise": %d, "paidOn": %s, "nextCheckOn": "%s", "version": %d}}
            """.formatted(status, owedPaise, paidOn, nextCheckOn, version))
            .extractingPath("$.history[*].type").asArray().containsExactly((Object[]) history);
    }

    private static void assertRefused(MvcTestResult result, String wrongField) {
        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors").asMap().containsOnlyKeys(wrongField);
    }

    private static List<Integer> atTheSameMoment(Callable<Integer> request) throws Exception {
        List<Integer> statuses = new ArrayList<>();
        try (var threads = Executors.newFixedThreadPool(8)) {
            for (var status : threads.invokeAll(Collections.nCopies(8, request))) {
                statuses.add(status.get());
            }
        }
        return statuses;
    }

    private MvcTestResult pay(long amount, String paidOn) {
        return pay(UUID.randomUUID(), amount, paidOn);
    }

    private MvcTestResult pay(UUID key, long amount, String paidOn) {
        return send(asha, HttpMethod.POST, website + "/payments", key,
            "{\"amountPaise\": %d, \"paidOn\": \"%s\"}".formatted(amount, paidOn));
    }

    private MvcTestResult remove(String user, String paymentId) {
        return send(user, HttpMethod.DELETE, website + "/payments/" + paymentId, "");
    }

    private MvcTestResult changeStatus(String status, int version) {
        return send(asha, HttpMethod.PATCH, website,
            "{\"status\": \"%s\", \"version\": %d}".formatted(status, version));
    }

    private MvcTestResult correctAmount(long amount, int version) {
        return send(asha, HttpMethod.PUT, website, """
            {"work": "Website design", "amountPaise": %d, "dueDate": "2027-01-10", "version": %d}
            """.formatted(amount, version));
    }

    private MvcTestResult get(String address) {
        return send(asha, HttpMethod.GET, address, "");
    }

    private MvcTestResult send(String user, HttpMethod method, String address, String json) {
        return send(user, method, address, UUID.randomUUID(), json);
    }

    private MvcTestResult send(String user, HttpMethod method, String address, UUID key, String json) {
        return mvc.method(method).uri("/api/v1" + address).with(signedInAs(user)).header("Idempotency-Key", key)
            .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private static String read(MvcTestResult result, String wanted) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), wanted);
    }
}
