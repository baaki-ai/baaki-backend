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

    /** The given day, or the first late day if that comes later. Nobody should be chased before the money is due. */
    public LocalDate notBeforeLate(LocalDate day) {
        LocalDate firstLateDay = dueDate.plusDays(1);
        return day.isAfter(firstLateDay) ? day : firstLateDay;
    }
}
