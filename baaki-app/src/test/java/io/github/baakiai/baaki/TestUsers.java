package io.github.baakiai.baaki;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import org.springframework.test.web.servlet.request.RequestPostProcessor;

public final class TestUsers {

    public static RequestPostProcessor signedInAs(String user) {
        return jwt().jwt(token -> token.subject(user + "-id").claim("email", user + "@example.com"));
    }

    private TestUsers() {
    }
}
