package io.github.baakiai.baaki.client;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class ClientRepository {

    private final JdbcClient jdbc;

    Client add(UUID userId, NewClient client) {
        return jdbc.sql("""
                        INSERT INTO client (user_id, client_id, name, contact)
                        VALUES (:userId, :clientId, :name, :contact)
                        RETURNING client_id, name, contact, tone
                        """)
            .param("userId", userId)
            .param("clientId", UUID.randomUUID())
            .param("name", client.name())
            .param("contact", client.contact())
            .query(Client.class)
            .single();
    }

    List<Client> findAll(UUID userId) {
        return jdbc.sql("""
                        SELECT client_id, name, contact, tone
                        FROM client
                        WHERE user_id = :userId
                        ORDER BY lower(name), client_id
                        """)
            .param("userId", userId)
            .query(Client.class)
            .list();
    }
}
