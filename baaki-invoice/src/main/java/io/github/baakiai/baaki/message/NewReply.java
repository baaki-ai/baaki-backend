package io.github.baakiai.baaki.message;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** The date is only for a promise. */
record NewReply(
        @NotNull ReplyType type,
        @NotBlank @Size(max = 2000) String body,
        LocalDate promisedOn) {
}
