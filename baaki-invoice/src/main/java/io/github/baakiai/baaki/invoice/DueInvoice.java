package io.github.baakiai.baaki.invoice;

import java.time.LocalDate;
import java.util.UUID;

/** An invoice that needs the user today. The last event is the reason, such as a client saying they have paid. */
record DueInvoice(
        UUID invoiceId, String clientName, String work, long amountPaise, long owedPaise, LocalDate dueDate,
        EventType lastEvent) {
}
