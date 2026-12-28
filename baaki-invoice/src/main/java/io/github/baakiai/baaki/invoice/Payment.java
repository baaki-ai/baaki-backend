package io.github.baakiai.baaki.invoice;

import java.time.LocalDate;
import java.util.UUID;

public record Payment(UUID paymentId, long amountPaise, LocalDate paidOn) {
}
