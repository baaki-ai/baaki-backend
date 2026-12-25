package io.github.baakiai.baaki.client;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.baakiai.baaki.common.validation.ValidTone;

/** A null tone goes back to the user's usual one. It must be sent, so forgetting it can't clear the tone. */
record ClientChange(@JsonProperty(required = true) @ValidTone String tone) {
}
