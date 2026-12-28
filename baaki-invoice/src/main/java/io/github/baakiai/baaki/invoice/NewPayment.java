package io.github.baakiai.baaki.invoice;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/** The date is the day the money arrived, which may be earlier than today. */
record NewPayment(@ValidAmount Long amountPaise, @NotNull LocalDate paidOn) {
}
