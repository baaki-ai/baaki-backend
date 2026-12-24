package io.github.baakiai.baaki.account;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AccountController {

    private final AccountService accounts;

    AccountController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/api/v1/me")
    Account me(@AuthenticationPrincipal Jwt token) {
        return accounts.findOrCreate(
            token.getSubject(), token.getClaimAsString("email"), token.getClaimAsString("name"));
    }

    @PutMapping("/api/v1/me")
    Account saveSetup(@AuthenticationPrincipal Jwt token, @Valid @RequestBody SetupRequest setup) {
        return accounts.saveSetup(me(token).userId(), setup);
    }
}
