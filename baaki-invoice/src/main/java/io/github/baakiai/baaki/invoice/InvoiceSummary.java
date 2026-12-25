package io.github.baakiai.baaki.invoice;

import java.time.LocalDate;
import java.util.UUID;

/** One line in the list of invoices. */
record InvoiceSummary(
        UUID invoiceId,
        UUID clientId,
        String clientName,
        String work,
        long amountPaise,
        LocalDate dueDate,
        InvoiceStatus status) {
}
