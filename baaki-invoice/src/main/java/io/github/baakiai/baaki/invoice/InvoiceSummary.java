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
        long owedPaise,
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

    /** When to look at this invoice again if its due date was wrong. A later check the user is waiting for stays. */
    LocalDate nextCheckIfDue(LocalDate correctDueDate) {
        LocalDate firstLateDay = dueDate.plusDays(1);
        LocalDate correctFirstLateDay = correctDueDate.plusDays(1);
        if (nextCheckOn.equals(firstLateDay)) {
            return correctFirstLateDay;
        }
        // A check before the invoice is late has its own reason, such as a client who says it's paid
        boolean tooEarly = nextCheckOn.isAfter(firstLateDay) && nextCheckOn.isBefore(correctFirstLateDay);
        return tooEarly ? correctFirstLateDay : nextCheckOn;
    }
}
