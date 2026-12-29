package io.github.baakiai.baaki.export;

import io.github.baakiai.baaki.account.Account;
import io.github.baakiai.baaki.client.ClientSummary;
import io.github.baakiai.baaki.invoice.InvoiceDetails;
import java.time.Instant;
import java.util.List;

/** Everything a user saved in Baaki. */
record AccountData(Instant exportedAt, Account account, List<ClientSummary> clients, List<InvoiceDetails> invoices) {
}
