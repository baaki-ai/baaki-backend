package io.github.baakiai.baaki.invoice;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** All the details of an invoice that can be corrected, and the version the user was looking at. */
record Correction(
        @NotBlank @Size(max = 200) String work,
        @ValidAmount Long amountPaise,
        @NotNull LocalDate dueDate,
        @NotNull Integer version) {

    boolean matches(InvoiceSummary invoice) {
        return work.equals(invoice.work())
            && amountPaise == invoice.amountPaise()
            && dueDate.equals(invoice.dueDate());
    }
}
