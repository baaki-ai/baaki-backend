package io.github.baakiai.baaki.client;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record NewClient(
        @NotBlank @Size(max = 100) String name,
        @ValidContactPerson String contactPerson,
        @ValidContact String contact) {
}
