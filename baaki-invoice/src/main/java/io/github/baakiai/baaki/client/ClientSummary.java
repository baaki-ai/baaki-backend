package io.github.baakiai.baaki.client;

import java.util.UUID;

/** One line in the list of clients, with the total they still owe. */
public record ClientSummary(
        UUID clientId, String name, String contactPerson, String contact, String tone, long unpaidPaise) {
}
