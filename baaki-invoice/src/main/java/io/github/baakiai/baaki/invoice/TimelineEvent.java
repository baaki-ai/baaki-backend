package io.github.baakiai.baaki.invoice;

import java.time.Instant;

public record TimelineEvent(EventType type, Instant createdAt) {
}
