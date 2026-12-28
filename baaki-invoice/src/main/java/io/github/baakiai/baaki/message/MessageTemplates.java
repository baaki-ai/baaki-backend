package io.github.baakiai.baaki.message;

import io.github.baakiai.baaki.invoice.InvoiceSummary;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** Only the wording. DraftService decides whether there is anything to send. */
final class MessageTemplates {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    static Messages write(InvoiceSummary invoice, String contactPerson, String signOff, LocalDate today) {
        String greeting = contactPerson == null ? "Hello," : "Hi %s,".formatted(contactPerson);
        String owed = Rupees.format(invoice.owedPaise());
        boolean partPaid = invoice.owedPaise() < invoice.amountPaise();
        String theInvoice = partPaid
            ? "the remaining %s of my invoice for %s".formatted(owed, invoice.work())
            : "my invoice for %s (%s)".formatted(invoice.work(), owed);
        String dueDate = invoice.dueDate().format(DATE);
        long daysLate = ChronoUnit.DAYS.between(invoice.dueDate(), today);

        if (daysLate <= 0) {
            String note = """
                %s hope you're well! A quick note that %s is due on %s. Let me know if you need anything from me.

                %s""".formatted(greeting, theInvoice, dueDate, signOff);
            return new Messages(note, note, note);
        }

        String late = daysLate == 1 ? "1 day late" : daysLate + " days late";
        String gentle = partPaid
            ? """
                %s hope you're well! Thank you for paying part of my invoice for %s. \
                The remaining %s was due on %s. Could you let me know when to expect it?

                %s""".formatted(greeting, invoice.work(), owed, dueDate, signOff)
            : """
                %s hope you're well! Just checking that %s reached you. It was due on %s. \
                Could you let me know when to expect the payment? Thank you!

                %s""".formatted(greeting, theInvoice, dueDate, signOff);
        return new Messages(
            gentle,
            """
                %s %s was due on %s and is now %s. \
                Could you please pay it this week, or tell me the date you'll pay?

                %s""".formatted(greeting, theInvoice, dueDate, late, signOff),
            """
                %s %s was due on %s and is now %s. \
                Please pay it within 7 days, or reply with a firm payment date. \
                I'd like to settle this directly with you.

                %s""".formatted(greeting, theInvoice, dueDate, late, signOff));
    }

    private MessageTemplates() {
    }
}
