package io.github.baakiai.baaki.client;

import java.util.UUID;

/** Someone the user sends invoices to. An empty tone means the user's usual one. */
public record Client(UUID clientId, String name, String contactPerson, String contact, String tone) {
}
