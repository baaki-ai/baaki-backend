package io.github.baakiai.baaki.client;

import io.github.baakiai.baaki.account.AccountService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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
    List<Client> list(@AuthenticationPrincipal Jwt token) {
        return clients.findAll(accounts.findOrCreate(token).userId());
    }
}
