package io.github.baakiai.baaki.invoice;

import java.util.List;

/** One invoice, its payments, and everything that happened to it. Both lists are oldest first. */
public record InvoiceDetails(InvoiceSummary invoice, List<Payment> payments, List<TimelineEvent> history) {
}
