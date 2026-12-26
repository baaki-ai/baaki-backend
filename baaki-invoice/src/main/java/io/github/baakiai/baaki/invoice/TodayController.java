package io.github.baakiai.baaki.invoice;

import io.github.baakiai.baaki.account.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/today")
@RequiredArgsConstructor
class TodayController {

    private final AccountService accounts;
    private final InvoiceService invoices;

    @GetMapping
    Today today(@AuthenticationPrincipal Jwt token) {
        return invoices.findToday(accounts.findOrCreate(token).userId());
    }
}
