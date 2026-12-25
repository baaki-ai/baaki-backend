package io.github.baakiai.baaki.client;

import io.github.baakiai.baaki.common.error.NotFoundException;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
class ClientService {

    private final ClientRepository clients;

    Client add(UUID userId, NewClient newClient) {
        Client client = clients.add(userId, newClient);
        log.info("Client added: userId={}, clientId={}", userId, client.clientId());
        return client;
    }

    List<Client> findAll(UUID userId) {
        return clients.findAll(userId);
    }

    Client change(UUID userId, UUID clientId, ClientChange change) {
        Client client = clients.setTone(userId, clientId, change.tone())
            .orElseThrow(() -> new NotFoundException("Client not found"));
        log.info("Client tone changed: userId={}, clientId={}", userId, clientId);
        return client;
    }
}
