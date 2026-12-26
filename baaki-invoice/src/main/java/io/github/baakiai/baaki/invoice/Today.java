package io.github.baakiai.baaki.invoice;

import java.util.List;

/** The total covers every late invoice, including those that are waiting for a client and aren't in the list. */
record Today(long latePaise, List<DueInvoice> invoices) {
}
