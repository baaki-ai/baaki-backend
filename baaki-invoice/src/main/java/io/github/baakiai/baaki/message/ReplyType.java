package io.github.baakiai.baaki.message;

import io.github.baakiai.baaki.invoice.EventType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** What a client's reply means. The user chooses it. */
@Getter
@RequiredArgsConstructor
enum ReplyType {
    PROMISE(EventType.CLIENT_PROMISED),
    PROBLEM(EventType.CLIENT_REPORTED_PROBLEM),
    SAYS_PAID(EventType.CLIENT_SAYS_PAID),
    OTHER(EventType.CLIENT_REPLIED);

    private final EventType event;
}
