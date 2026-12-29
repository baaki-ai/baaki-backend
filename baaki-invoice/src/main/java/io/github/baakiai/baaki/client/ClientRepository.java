package io.github.baakiai.baaki.client;

import java.util.List;
import java.util.Optional;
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
                        INSERT INTO client (user_id, client_id, name, contact_person, contact)
                        VALUES (:userId, :clientId, :name, :contactPerson, :contact)
                        RETURNING client_id, name, contact_person, contact, tone
                        """)
            .param("userId", userId)
            .param("clientId", UUID.randomUUID())
            .param("name", client.name())
            .param("contactPerson", client.contactPerson())
            .param("contact", Contacts.standardize(client.contact()))
            .query(Client.class)
            .single();
    }

    /** LEFT JOIN keeps clients who owe nothing. */
    List<ClientSummary> findAll(UUID userId) {
        return jdbc.sql("""
                        SELECT c.client_id, c.name, c.contact_person, c.contact, c.tone,
                               coalesce(sum(o.owed_paise), 0) AS unpaid_paise
                        FROM client c
                        LEFT JOIN invoice i
                          ON i.user_id = c.user_id AND i.client_id = c.client_id AND i.status = 'UNPAID'
                        LEFT JOIN invoice_owed o ON o.user_id = i.user_id AND o.invoice_id = i.invoice_id
                        WHERE c.user_id = :userId
                        GROUP BY c.user_id, c.client_id
                        ORDER BY lower(c.name), c.client_id
                        """)
            .param("userId", userId)
            .query(ClientSummary.class)
            .list();
    }

    /** Finds nothing if the client belongs to someone else. */
    Optional<Client> findById(UUID userId, UUID clientId) {
        return jdbc.sql("""
                        SELECT client_id, name, contact_person, contact, tone
                        FROM client
                        WHERE user_id = :userId AND client_id = :clientId
                        """)
            .param("userId", userId)
            .param("clientId", clientId)
            .query(Client.class)
            .optional();
    }

    boolean exists(UUID userId, UUID clientId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM client WHERE user_id = :userId AND client_id = :clientId)")
            .param("userId", userId)
            .param("clientId", clientId)
            .query(Boolean.class)
            .single();
    }

    /** Finds nothing if the client belongs to someone else. */
    Optional<Client> setTone(UUID userId, UUID clientId, String tone) {
        return jdbc.sql("""
                        UPDATE client
                        SET tone = :tone, updated_at = now()
                        WHERE user_id = :userId AND client_id = :clientId
                        RETURNING client_id, name, contact_person, contact, tone
                        """)
            .param("tone", tone)
            .param("userId", userId)
            .param("clientId", clientId)
            .query(Client.class)
            .optional();
    }

    /** Finds nothing if the client belongs to someone else. */
    Optional<Client> setName(UUID userId, UUID clientId, String name) {
        return jdbc.sql("""
                        UPDATE client
                        SET name = :name, updated_at = now()
                        WHERE user_id = :userId AND client_id = :clientId
                        RETURNING client_id, name, contact_person, contact, tone
                        """)
            .param("name", name)
            .param("userId", userId)
            .param("clientId", clientId)
            .query(Client.class)
            .optional();
    }

    /** Finds nothing if the client belongs to someone else. */
    Optional<Client> setContact(UUID userId, UUID clientId, ContactChange change) {
        return jdbc.sql("""
                        UPDATE client
                        SET contact_person = :contactPerson, contact = :contact, updated_at = now()
                        WHERE user_id = :userId AND client_id = :clientId
                        RETURNING client_id, name, contact_person, contact, tone
                        """)
            .param("contactPerson", change.contactPerson())
            .param("contact", Contacts.standardize(change.contact()))
            .param("userId", userId)
            .param("clientId", clientId)
            .query(Client.class)
            .optional();
    }
}
