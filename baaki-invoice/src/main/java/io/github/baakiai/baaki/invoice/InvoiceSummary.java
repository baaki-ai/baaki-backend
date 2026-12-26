package io.github.baakiai.baaki.invoice;

import java.time.LocalDate;
import java.util.UUID;

/** An invoice with its client's name. */
public record InvoiceSummary(
        UUID invoiceId,
        UUID clientId,
        String clientName,
        String work,
        long amountPaise,
        LocalDate dueDate,
        InvoiceStatus status,
        LocalDate paidOn,
        LocalDate nextCheckOn,
        int version) {
}
