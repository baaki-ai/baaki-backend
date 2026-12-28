package io.github.baakiai.baaki.invoice;

import io.github.baakiai.baaki.account.AccountService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/invoices")
@RequiredArgsConstructor
class InvoiceController {

    private final AccountService accounts;
    private final InvoiceService invoices;
    private final PaymentService payments;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Invoice add(
        @AuthenticationPrincipal Jwt token,
        @RequestHeader("Idempotency-Key") UUID requestKey,
        @Valid @RequestBody NewInvoice invoice) {
        return invoices.add(accounts.findOrCreate(token).userId(), requestKey, invoice);
    }

    @GetMapping
    List<InvoiceSummary> list(@AuthenticationPrincipal Jwt token, @RequestParam Optional<InvoiceStatus> status) {
        return invoices.findAll(accounts.findOrCreate(token).userId(), status);
    }

    @GetMapping("/{invoiceId}")
    InvoiceDetails find(@AuthenticationPrincipal Jwt token, @PathVariable UUID invoiceId) {
        return invoices.find(accounts.findOrCreate(token).userId(), invoiceId);
    }

    @PatchMapping("/{invoiceId}")
    InvoiceDetails changeStatus(
        @AuthenticationPrincipal Jwt token, @PathVariable UUID invoiceId, @Valid @RequestBody StatusChange change) {
        return payments.changeStatus(accounts.findOrCreate(token).userId(), invoiceId, change);
    }

    @PutMapping("/{invoiceId}")
    InvoiceDetails correct(
        @AuthenticationPrincipal Jwt token, @PathVariable UUID invoiceId, @Valid @RequestBody Correction correction) {
        return invoices.correct(accounts.findOrCreate(token).userId(), invoiceId, correction);
    }

    @DeleteMapping("/{invoiceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt token, @PathVariable UUID invoiceId) {
        invoices.delete(accounts.findOrCreate(token).userId(), invoiceId);
    }
}
