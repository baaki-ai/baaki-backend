package io.github.baakiai.baaki.client;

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
}
