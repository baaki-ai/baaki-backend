package io.github.baakiai.baaki.client;

import io.github.baakiai.baaki.account.AccountService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/clients")
@RequiredArgsConstructor
class ClientController {

    private final AccountService accounts;
    private final ClientService clients;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Client add(@AuthenticationPrincipal Jwt token, @Valid @RequestBody NewClient client) {
        return clients.add(accounts.findOrCreate(token).userId(), client);
    }

    @GetMapping
    List<ClientSummary> list(@AuthenticationPrincipal Jwt token) {
        return clients.findAll(accounts.findOrCreate(token).userId());
    }

    @PatchMapping("/{clientId}")
    Client change(
        @AuthenticationPrincipal Jwt token, @PathVariable UUID clientId, @Valid @RequestBody ClientChange change) {
        return clients.change(accounts.findOrCreate(token).userId(), clientId, change);
    }

    @PutMapping("/{clientId}/name")
    Client rename(
        @AuthenticationPrincipal Jwt token, @PathVariable UUID clientId, @Valid @RequestBody NameChange change) {
        return clients.rename(accounts.findOrCreate(token).userId(), clientId, change);
    }

    @PutMapping("/{clientId}/contact")
    Client changeContact(
        @AuthenticationPrincipal Jwt token, @PathVariable UUID clientId, @Valid @RequestBody ContactChange change) {
        return clients.changeContact(accounts.findOrCreate(token).userId(), clientId, change);
    }
}
