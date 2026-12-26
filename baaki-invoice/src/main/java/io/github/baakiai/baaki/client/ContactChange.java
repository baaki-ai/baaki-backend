package io.github.baakiai.baaki.client;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Null clears a value. Both must be sent, so forgetting one can't clear it. */
record ContactChange(
        @JsonProperty(required = true) @ValidContactPerson String contactPerson,
        @JsonProperty(required = true) @ValidContact String contact) {
}
