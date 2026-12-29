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
public class ClientService {

    private final ClientRepository clients;

    Client add(UUID userId, NewClient newClient) {
        Client client = clients.add(userId, newClient);
        log.info("Client added: userId={}, clientId={}", userId, client.clientId());
        return client;
    }

    public List<ClientSummary> findAll(UUID userId) {
        return clients.findAll(userId);
    }

    /** Throws if the client doesn't exist or belongs to someone else. */
    public Client find(UUID userId, UUID clientId) {
        return clients.findById(userId, clientId).orElseThrow(ClientService::notFound);
    }

    /** Throws if the client doesn't exist or belongs to someone else. */
    public void checkExists(UUID userId, UUID clientId) {
        if (!clients.exists(userId, clientId)) {
            throw notFound();
        }
    }

    Client change(UUID userId, UUID clientId, ClientChange change) {
        Client client = clients.setTone(userId, clientId, change.tone())
            .orElseThrow(ClientService::notFound);
        log.info("Client tone changed: userId={}, clientId={}", userId, clientId);
        return client;
    }

    Client rename(UUID userId, UUID clientId, NameChange change) {
        Client client = clients.setName(userId, clientId, change.name())
            .orElseThrow(ClientService::notFound);
        log.info("Client renamed: userId={}, clientId={}", userId, clientId);
        return client;
    }

    Client changeContact(UUID userId, UUID clientId, ContactChange change) {
        Client client = clients.setContact(userId, clientId, change)
            .orElseThrow(ClientService::notFound);
        log.info("Client contact changed: userId={}, clientId={}", userId, clientId);
        return client;
    }

    private static NotFoundException notFound() {
        return new NotFoundException("Client not found");
    }
}
