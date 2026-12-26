package io.github.baakiai.baaki.invoice;

import java.time.LocalDate;
import java.util.UUID;

record Invoice(
        UUID invoiceId,
        UUID clientId,
        String work,
        long amountPaise,
        LocalDate dueDate,
        InvoiceStatus status,
        LocalDate nextCheckOn,
        int version) {
}
