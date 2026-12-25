package io.github.baakiai.baaki.invoice;

import java.time.Instant;

record TimelineEvent(EventType type, Instant createdAt) {
}
