package io.github.baakiai.baaki.message;

import io.github.baakiai.baaki.account.AccountService;
import io.github.baakiai.baaki.invoice.InvoiceDetails;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Baaki never sends messages. This only records that the user sent one. */
@RestController
@RequestMapping("/api/v1/invoices/{invoiceId}/messages")
@RequiredArgsConstructor
class MessageController {

    private final AccountService accounts;
    private final MessageService messages;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    InvoiceDetails recordSent(
        @AuthenticationPrincipal Jwt token,
        @PathVariable UUID invoiceId,
        @RequestHeader("Idempotency-Key") UUID requestKey,
        @Valid @RequestBody SentMessage message) {
        return messages.recordSent(accounts.findOrCreate(token).userId(), invoiceId, requestKey, message);
    }
}
