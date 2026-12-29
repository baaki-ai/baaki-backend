package io.github.baakiai.baaki.invoice;

import static io.github.baakiai.baaki.TestUsers.signedInAs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.jayway.jsonpath.JsonPath;
import io.github.baakiai.baaki.TestDatabase;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Each test uses its own person, so their lists don't mix. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class TodayTests {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    Clock clock;

    @BeforeEach
    void itIsThe16th() {
        // 1:30 in the morning of the 16th in India, but still the 15th in UTC
        setTime("2027-01-15T20:00:00Z");
    }

    @Test
    void listsUnpaidInvoicesThatAreLateWithTheMostOverdueFirst() throws Exception {
        String bluepeak = addClient("y-asha");
        addInvoice("y-asha", bluepeak, "One day late", 200, "2027-01-15");
        addInvoice("y-asha", bluepeak, "Due today", 400, "2027-01-16");
        addInvoice("y-asha", bluepeak, "Very late", 100, "2026-11-01");
        String paid = addInvoice("y-asha", bluepeak, "Paid", 800, "2026-12-01");
        send("y-asha", HttpMethod.POST, "/api/v1/invoices/" + paid + "/payments",
            "{\"amountPaise\": 800, \"paidOn\": \"2027-01-14\"}");

        assertThat(today("y-asha")).hasStatus(200).bodyJson().isLenientlyEqualTo("""
            {"latePaise": 300, "invoices": [
              {"clientName": "Bluepeak", "work": "Very late", "amountPaise": 100, "dueDate": "2026-11-01",
               "lastEvent": "CREATED"},
              {"work": "One day late"}]}
            """);
    }

    @Test
    void aReminderHidesAnInvoiceForThreeDaysButStillCountsItAsLate() throws Exception {
        String website = addInvoice("y-meera", addClient("y-meera"), "Website", 100, "2027-01-10");
        send("y-meera", HttpMethod.POST, "/api/v1/invoices/" + website + "/messages",
            "{\"tone\": \"gentle\", \"body\": \"Any news?\"}");
        assertToday("y-meera", "{\"latePaise\": 100, \"invoices\": []}");

        setTime("2027-01-18T12:00:00Z");
        assertToday("y-meera", "{\"latePaise\": 100, \"invoices\": []}");

        setTime("2027-01-19T12:00:00Z");
        assertToday("y-meera", "{\"invoices\": [{\"work\": \"Website\", \"lastEvent\": \"REMINDER_SENT\"}]}");
    }

    @Test
    void aMissedInvoiceStaysUntilTheUserActs() throws Exception {
        addInvoice("y-tara", addClient("y-tara"), "Website", 100, "2027-01-10");

        setTime("2027-03-01T12:00:00Z");

        assertToday("y-tara", "{\"invoices\": [{\"work\": \"Website\"}]}");
    }

    @Test
    void saysWhatHappenedLast() throws Exception {
        String website = addInvoice("y-divya", addClient("y-divya"), "Website", 100, "2027-01-30");
        reply("y-divya", website, "OTHER");
        reply("y-divya", website, "SAYS_PAID");

        assertToday("y-divya", "{\"latePaise\": 0, \"invoices\": [{\"lastEvent\": \"CLIENT_SAYS_PAID\"}]}");
    }

    @Test
    void neverShowsSomeoneElsesInvoices() throws Exception {
        addInvoice("y-ravi", addClient("y-ravi"), "Secret work", 100, "2027-01-10");

        assertThat(today("y-kabir")).hasStatus(200).bodyJson().isStrictlyEqualTo("{\"latePaise\": 0, \"invoices\": []}");
    }

    private void setTime(String time) {
        when(clock.instant()).thenReturn(Instant.parse(time));
    }

    private void assertToday(String user, String expected) {
        assertThat(today(user)).hasStatus(200).bodyJson().isLenientlyEqualTo(expected);
    }

    private MvcTestResult today(String user) {
        return mvc.get().uri("/api/v1/today").with(signedInAs(user)).exchange();
    }

    private void reply(String user, String invoiceId, String type) {
        send(user, HttpMethod.POST, "/api/v1/invoices/" + invoiceId + "/replies",
            "{\"type\": \"%s\", \"body\": \"Hello\"}".formatted(type));
    }

    private String addClient(String user) throws Exception {
        return read(send(user, HttpMethod.POST, "/api/v1/clients", "{\"name\": \"Bluepeak\"}"), "$.clientId");
    }

    private String addInvoice(String user, String clientId, String work, long paise, String dueDate) throws Exception {
        return read(send(user, HttpMethod.POST, "/api/v1/invoices", """
            {"clientId": "%s", "work": "%s", "amountPaise": %d, "dueDate": "%s"}
            """.formatted(clientId, work, paise, dueDate)), "$.invoiceId");
    }

    private MvcTestResult send(String user, HttpMethod method, String address, String json) {
        MvcTestResult result = mvc.method(method).uri(address).with(signedInAs(user))
            .header("Idempotency-Key", UUID.randomUUID())
            .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
        assertThat(result).hasStatus2xxSuccessful();
        return result;
    }

    private static String read(MvcTestResult result, String wanted) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), wanted);
    }
}
