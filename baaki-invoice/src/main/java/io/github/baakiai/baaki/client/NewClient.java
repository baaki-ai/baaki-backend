package io.github.baakiai.baaki.client;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record NewClient(
        @NotBlank @Size(max = 100) String name,
        @Pattern(regexp = EMAIL + "|" + PHONE, message = "must be an email or a phone number") String contact) {

    private static final String EMAIL = "[^@\\s]{1,64}@[^@\\s]{1,255}";
    private static final String PHONE = "\\+?[0-9][0-9 -]{6,18}[0-9]";
}
