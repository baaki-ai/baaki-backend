package io.github.baakiai.baaki.invoice;

import static io.github.baakiai.baaki.TestUsers.signedInAs;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import io.github.baakiai.baaki.TestDatabase;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Each test uses its own person, so their lists don't mix. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class ListInvoicesTests {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcClient jdbc;

    @Test
    void listsInvoicesNewestFirstWithTheClientsName() throws Exception {
        String bluepeak = addClient("l-asha", "Bluepeak");
        addInvoice("l-asha", bluepeak, "Logo", 1850000);
        addInvoice("l-asha", bluepeak, "Website", 4500000);

        assertThat(get("l-asha", "/api/v1/invoices")).hasStatus(200).bodyJson().isLenientlyEqualTo("""
            [{"clientName": "Bluepeak", "work": "Website", "amountPaise": 4500000,
              "dueDate": "2027-01-10", "nextCheckOn": "2027-01-11", "status": "UNPAID"},
             {"clientName": "Bluepeak", "work": "Logo", "amountPaise": 1850000}]
            """);
    }

    @Test
    void filtersByStatus() throws Exception {
        String bluepeak = addClient("l-meera", "Bluepeak");
        addInvoice("l-meera", bluepeak, "Logo", 1850000);
        markPaid(addInvoice("l-meera", bluepeak, "Website", 4500000));

        assertWorks("/api/v1/invoices?status=UNPAID", "Logo");
        assertWorks("/api/v1/invoices?status=PAID", "Website");
        assertWorks("/api/v1/invoices", "Website", "Logo");
    }

    @Test
    void refusesAnUnknownStatus() {
        assertThat(get("l-meera", "/api/v1/invoices?status=LATE")).hasStatus(400);
    }

    @Test
    void neverShowsSomeoneElsesInvoices() throws Exception {
        addInvoice("l-ravi", addClient("l-ravi", "Ravi's client"), "Secret work", 100);

        assertThat(get("l-kabir", "/api/v1/invoices")).hasStatus(200).bodyJson().isStrictlyEqualTo("[]");
    }

    @Test
    void addsUpWhatEachClientOwes() throws Exception {
        String bluepeak = addClient("l-divya", "Bluepeak");
        String kettle = addClient("l-divya", "Kettle");
        addClient("l-divya", "Northline");
        addInvoice("l-divya", bluepeak, "Logo", 1850000);
        addInvoice("l-divya", bluepeak, "Website", 4500000);
        markPaid(addInvoice("l-divya", bluepeak, "Poster", 900000));
        markPaid(addInvoice("l-divya", kettle, "Menu", 700000));

        assertThat(get("l-divya", "/api/v1/clients")).bodyJson().isLenientlyEqualTo("""
            [{"name": "Bluepeak", "unpaidPaise": 6350000},
             {"name": "Kettle", "unpaidPaise": 0},
             {"name": "Northline", "unpaidPaise": 0}]
            """);
    }

    private void assertWorks(String address, String... works) {
        assertThat(get("l-meera", address)).bodyJson().extractingPath("$[*].work").asArray()
            .containsExactly((Object[]) works);
    }

    private MvcTestResult get(String user, String address) {
        return mvc.get().uri(address).with(signedInAs(user)).exchange();
    }

    private String addClient(String user, String name) throws Exception {
        return JsonPath.read(mvc.post().uri("/api/v1/clients").with(signedInAs(user))
            .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"%s\"}".formatted(name))
            .exchange().getResponse().getContentAsString(), "$.clientId");
    }

    private String addInvoice(String user, String clientId, String work, long amountPaise) throws Exception {
        return JsonPath.read(mvc.post().uri("/api/v1/invoices").with(signedInAs(user))
            .header("Idempotency-Key", UUID.randomUUID())
            .contentType(MediaType.APPLICATION_JSON).content("""
                {"clientId": "%s", "work": "%s", "amountPaise": %d, "dueDate": "2027-01-10"}
                """.formatted(clientId, work, amountPaise))
            .exchange().getResponse().getContentAsString(), "$.invoiceId");
    }

    private void markPaid(String invoiceId) {
        jdbc.sql("UPDATE invoice SET status = 'PAID', paid_on = '2027-01-15' WHERE invoice_id = :id")
            .param("id", UUID.fromString(invoiceId)).update();
    }
}
