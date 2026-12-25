package io.github.baakiai.baaki.account;

import io.github.baakiai.baaki.common.validation.ValidTone;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record SetupRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 100) String signOff,
        @NotNull @ValidTone String tone) {
}
