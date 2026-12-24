package io.github.baakiai.baaki.account;

import java.util.UUID;

public record Account(UUID userId, String email, String name, String signOff, String tone) {
}
