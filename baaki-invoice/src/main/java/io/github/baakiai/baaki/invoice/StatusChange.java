package io.github.baakiai.baaki.invoice;

import jakarta.validation.constraints.NotNull;

/** The version is the one the user was looking at, so a change based on old details can be refused. */
record StatusChange(@NotNull InvoiceStatus status, @NotNull Integer version) {
}
