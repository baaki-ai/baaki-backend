package io.github.baakiai.baaki.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record SetupRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 100) String signOff,
        @NotNull @Pattern(regexp = "gentle|neutral|firm", message = "must be gentle, neutral or firm") String tone) {
}
