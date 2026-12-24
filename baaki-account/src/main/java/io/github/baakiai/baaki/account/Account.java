package io.github.baakiai.baaki.account;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;

public record Account(UUID userId, String email, String name, String signOff, String tone) {

    @JsonProperty
    public boolean setupComplete() {
        return name != null && signOff != null && tone != null;
    }
}
