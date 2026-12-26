package io.github.baakiai.baaki.invoice;

import java.util.List;

/** One invoice, and everything that happened to it, oldest first. */
public record InvoiceDetails(InvoiceSummary invoice, List<TimelineEvent> history) {
}
