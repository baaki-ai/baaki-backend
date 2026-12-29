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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class DraftTests {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    Clock clock;

    String bluepeak;

    @BeforeEach
    void ashaHasAClient() throws Exception {
        // 1:30 in the morning of the 16th in India, but still the 15th in UTC
        when(clock.instant()).thenReturn(Instant.parse("2027-01-15T20:00:00Z"));
        send(HttpMethod.PUT, "/api/v1/me", "{\"name\": \"Asha\", \"signOff\": \"Thanks, Asha\", \"tone\": \"gentle\"}");
        bluepeak = read(send(HttpMethod.POST, "/api/v1/clients",
            "{\"name\": \"Bluepeak\", \"contactPerson\": \"Rohan\"}"), "$.clientId");
    }

    @Test
    void writesALateInvoiceInThreeTones() throws Exception {
        String invoice = addInvoice("2027-01-10");

        assertThat(message(invoice, "gentle")).isEqualTo("""
            Hi Rohan, hope you're well! Just checking that my invoice for Website design (₹1,00,019.50) reached you. \
            It was due on 10 Jan 2027. Could you let me know when to expect the payment? Thank you!

            Thanks, Asha""");
        assertThat(message(invoice, "neutral")).isEqualTo("""
            Hi Rohan, my invoice for Website design (₹1,00,019.50) was due on 10 Jan 2027 and is now 6 days late. \
            Could you please pay it this week, or tell me the date you'll pay?

            Thanks, Asha""");
        assertThat(message(invoice, "firm")).isEqualTo("""
            Hi Rohan, my invoice for Website design (₹1,00,019.50) was due on 10 Jan 2027 and is now 6 days late. \
            Please pay it within 7 days, or reply with a firm payment date. I'd like to settle this directly with you.

            Thanks, Asha""");
    }

    @Test
    void doesNotCallAnInvoiceLateOnItsDueDate() throws Exception {
        assertThat(message(addInvoice("2027-01-16"), "firm")).isEqualTo("""
            Hi Rohan, hope you're well! A quick note that my invoice for Website design (₹1,00,019.50) \
            is due on 16 Jan 2027. Let me know if you need anything from me.

            Thanks, Asha""");
        assertThat(message(addInvoice("2027-01-15"), "firm")).contains("is now 1 day late.");
    }

    @Test
    void saysHelloWithoutAContactPerson() throws Exception {
        send(HttpMethod.PUT, "/api/v1/clients/" + bluepeak + "/contact", "{\"contactPerson\": null, \"contact\": null}");

        assertThat(message(addInvoice("2027-01-10"), "gentle")).startsWith("Hello, hope you're well!");
    }

    @Test
    void startsWithTheClientsToneOrTheUsualOne() throws Exception {
        String invoice = addInvoice("2027-01-10");
        assertThat(read(drafts("d-asha", invoice), "$.tone")).isEqualTo("gentle");

        send(HttpMethod.PATCH, "/api/v1/clients/" + bluepeak, "{\"tone\": \"firm\"}");

        assertThat(read(drafts("d-asha", invoice), "$.tone")).isEqualTo("firm");
    }

    @Test
    void writesNothingForAPaidInvoice() throws Exception {
        String invoice = addInvoice("2027-01-10");
        send(HttpMethod.POST, "/api/v1/invoices/" + invoice + "/payments",
            "{\"amountPaise\": 10001950, \"paidOn\": \"2027-01-14\"}");

        assertThat(drafts("d-asha", invoice)).hasStatus(409);
    }

    @Test
    void needsTheSignOffFromSetup() throws Exception {
        String client = read(send("d-new", HttpMethod.POST, "/api/v1/clients", "{\"name\": \"Kettle\"}"), "$.clientId");
        String invoice = addInvoice("d-new", client, "2027-01-10");

        assertThat(drafts("d-new", invoice)).hasStatus(409);
    }

    @Test
    void someoneElsesInvoiceIsNotFound() throws Exception {
        assertThat(drafts("d-ravi", addInvoice("2027-01-10"))).hasStatus(404);
    }

    private String message(String invoiceId, String tone) throws Exception {
        return read(drafts("d-asha", invoiceId), "$.messages." + tone);
    }

    private MvcTestResult drafts(String user, String invoiceId) {
        return mvc.get().uri("/api/v1/invoices/{id}/drafts", invoiceId).with(signedInAs(user)).exchange();
    }

    private String addInvoice(String dueDate) throws Exception {
        return addInvoice("d-asha", bluepeak, dueDate);
    }

    private String addInvoice(String user, String clientId, String dueDate) throws Exception {
        return read(send(user, HttpMethod.POST, "/api/v1/invoices", """
            {"clientId": "%s", "work": "Website design", "amountPaise": 10001950, "dueDate": "%s"}
            """.formatted(clientId, dueDate)), "$.invoiceId");
    }

    private MvcTestResult send(HttpMethod method, String address, String json) {
        return send("d-asha", method, address, json);
    }

    private MvcTestResult send(String user, HttpMethod method, String address, String json) {
        MvcTestResult result = mvc.method(method).uri(address).with(signedInAs(user))
            .header("Idempotency-Key", UUID.randomUUID())
            .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
        assertThat(result).hasStatus2xxSuccessful();
        return result;
    }

    private static String read(MvcTestResult result, String wanted) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), wanted);
    }
}
