package io.github.baakiai.baaki.invoice;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

/** The due date may be in the past, because many people add an invoice only once it is late. */
record NewInvoice(
        @NotNull UUID clientId,
        @NotBlank @Size(max = 200) String work,
        @NotNull @Positive @Max(value = MAX_PAISE, message = "must be 100 crore rupees or less") Long amountPaise,
        @NotNull LocalDate dueDate) {

    private static final long MAX_PAISE = 100_000_000_000L;

    /** Nobody needs a reminder on the due date itself, so the first check is a day later. */
    LocalDate firstCheckOn() {
        return dueDate.plusDays(1);
    }

    boolean matches(Invoice invoice) {
        return clientId.equals(invoice.clientId())
            && work.equals(invoice.work())
            && amountPaise == invoice.amountPaise()
            && dueDate.equals(invoice.dueDate());
    }
}
