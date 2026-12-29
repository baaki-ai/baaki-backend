package io.github.baakiai.baaki.invoice;

import java.time.Instant;
import java.time.LocalDate;

/** The text is what the user sent or what the client replied. Only a promise has a date. */
public record TimelineEvent(EventType type, Instant createdAt, String text, LocalDate promisedOn) {
}
