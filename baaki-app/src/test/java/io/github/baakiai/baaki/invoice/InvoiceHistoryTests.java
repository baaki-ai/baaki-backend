package io.github.baakiai.baaki.invoice;

import static io.github.baakiai.baaki.TestUsers.signedInAs;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import io.github.baakiai.baaki.TestDatabase;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class InvoiceHistoryTests {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcClient jdbc;

    String website;

    @BeforeEach
    void ashaHasTwoInvoices() throws Exception {
        String bluepeak = post("/api/v1/clients", "{\"name\": \"Bluepeak\"}", "$.clientId");
        website = addInvoice(bluepeak, "Website design");
        addInvoice(bluepeak, "Logo");
    }

    @Test
    void showsTheInvoiceAndOnlyItsOwnHistory() {
        MvcTestResult result = open("h-asha", website);

        assertThat(result).hasStatus(200).bodyJson().isLenientlyEqualTo("""
            {"invoice": {"invoiceId": "%s", "clientName": "Bluepeak", "work": "Website design",
                         "amountPaise": 4500000, "dueDate": "2027-01-10", "status": "UNPAID", "version": 1},
             "history": [{"type": "CREATED"}]}
            """.formatted(website));
        assertThat(result).bodyJson().extractingPath("$.history[0].createdAt").asString().endsWith("Z");
    }

    @Test
    void listsTheOldestEventFirst() {
        addEvent("2030-01-01T10:00:00Z");
        addEvent("2020-01-01T10:00:00Z");

        assertThat(open("h-asha", website)).bodyJson().extractingPath("$.history[*].createdAt").asArray()
            .hasSize(3).startsWith("2020-01-01T10:00:00Z").endsWith("2030-01-01T10:00:00Z");
    }

    @Test
    void someoneElsesInvoiceLooksLikeOneThatDoesNotExist() throws Exception {
        MvcTestResult notHis = open("h-ravi", website);
        MvcTestResult notReal = open("h-ravi", UUID.randomUUID().toString());

        assertThat(notHis).hasStatus(404);
        assertThat(notReal).hasStatus(404);
        assertThat(notHis.getResponse().getContentAsString()).isEqualTo(notReal.getResponse().getContentAsString());
    }

    private MvcTestResult open(String user, String invoiceId) {
        return mvc.get().uri("/api/v1/invoices/{id}", invoiceId).with(signedInAs(user)).exchange();
    }

    private void addEvent(String time) {
        jdbc.sql("""
                INSERT INTO timeline_event (user_id, event_id, invoice_id, type, created_at)
                SELECT user_id, gen_random_uuid(), invoice_id, 'CREATED', CAST(:time AS timestamptz)
                FROM invoice WHERE invoice_id = :id
                """)
            .param("time", time).param("id", UUID.fromString(website)).update();
    }

    private String addInvoice(String clientId, String work) throws Exception {
        return post("/api/v1/invoices", """
            {"clientId": "%s", "work": "%s", "amountPaise": 4500000, "dueDate": "2027-01-10"}
            """.formatted(clientId, work), "$.invoiceId");
    }

    private String post(String address, String json, String wanted) throws Exception {
        return JsonPath.read(mvc.post().uri(address).with(signedInAs("h-asha"))
            .header("Idempotency-Key", UUID.randomUUID())
            .contentType(MediaType.APPLICATION_JSON).content(json)
            .exchange().getResponse().getContentAsString(), wanted);
    }
}
