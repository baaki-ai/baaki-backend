package io.github.baakiai.baaki.client;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Two clients may have the same name, because invoices belong to a client's ID. */
record NameChange(@NotBlank @Size(max = 100) String name) {
}
