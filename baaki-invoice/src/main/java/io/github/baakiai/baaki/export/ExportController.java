package io.github.baakiai.baaki.export;

import io.github.baakiai.baaki.account.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class ExportController {

    private final AccountService accounts;
    private final ExportService exports;

    @GetMapping("/api/v1/me/export")
    AccountData export(@AuthenticationPrincipal Jwt token) {
        return exports.export(accounts.findOrCreate(token));
    }
}
