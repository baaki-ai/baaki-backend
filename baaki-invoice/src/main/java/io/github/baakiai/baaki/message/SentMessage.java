package io.github.baakiai.baaki.message;

import io.github.baakiai.baaki.common.validation.ValidTone;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** What the user says they sent. They may have edited the draft, so the text comes from them. */
record SentMessage(
        @NotNull @ValidTone String tone,
        @NotBlank @Size(max = 2000) String body) {
}
