package io.github.baakiai.baaki.account;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import org.springframework.test.web.servlet.request.RequestPostProcessor;

final class TestUsers {

    static RequestPostProcessor signedInAs(String user) {
        return jwt().jwt(token -> token.subject(user + "-id").claim("email", user + "@example.com"));
    }

    private TestUsers() {
    }
}
