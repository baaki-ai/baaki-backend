package io.github.baakiai.baaki.invoice;

import io.github.baakiai.baaki.account.AccountService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/invoices/{invoiceId}/payments")
@RequiredArgsConstructor
class PaymentController {

    private final AccountService accounts;
    private final PaymentService payments;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    InvoiceDetails add(
        @AuthenticationPrincipal Jwt token,
        @PathVariable UUID invoiceId,
        @RequestHeader("Idempotency-Key") UUID requestKey,
        @Valid @RequestBody NewPayment payment) {
        return payments.add(accounts.findOrCreate(token).userId(), invoiceId, requestKey, payment);
    }

    @DeleteMapping("/{paymentId}")
    InvoiceDetails remove(
        @AuthenticationPrincipal Jwt token, @PathVariable UUID invoiceId, @PathVariable UUID paymentId) {
        return payments.remove(accounts.findOrCreate(token).userId(), invoiceId, paymentId);
    }
}
