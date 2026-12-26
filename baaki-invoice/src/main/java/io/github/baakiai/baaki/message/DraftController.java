package io.github.baakiai.baaki.message;

import io.github.baakiai.baaki.account.AccountService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/invoices/{invoiceId}/drafts")
@RequiredArgsConstructor
class DraftController {

    private final AccountService accounts;
    private final DraftService drafts;

    @GetMapping
    Drafts write(@AuthenticationPrincipal Jwt token, @PathVariable UUID invoiceId) {
        return drafts.write(accounts.findOrCreate(token), invoiceId);
    }
}
