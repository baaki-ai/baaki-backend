package io.github.baakiai.baaki.account;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class AccountController {

    private final AccountService accounts;

    @GetMapping("/api/v1/me")
    Account me(@AuthenticationPrincipal Jwt token) {
        return accounts.findOrCreate(token);
    }

    @PutMapping("/api/v1/me")
    Account saveSetup(@AuthenticationPrincipal Jwt token, @Valid @RequestBody SetupRequest setup) {
        return accounts.saveSetup(me(token).userId(), setup);
    }
}
