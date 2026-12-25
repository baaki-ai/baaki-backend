package io.github.baakiai.baaki.invoice;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class TimelineRepository {

    private final JdbcClient jdbc;

    void add(UUID userId, UUID invoiceId, EventType type) {
        jdbc.sql("""
                        INSERT INTO timeline_event (user_id, event_id, invoice_id, type)
                        VALUES (:userId, :eventId, :invoiceId, :type)
                        """)
            .param("userId", userId)
            .param("eventId", UUID.randomUUID())
            .param("invoiceId", invoiceId)
            .param("type", type.name())
            .update();
    }

    /** Oldest first. */
    List<TimelineEvent> findAll(UUID userId, UUID invoiceId) {
        return jdbc.sql("""
                        SELECT type, created_at
                        FROM timeline_event
                        WHERE user_id = :userId AND invoice_id = :invoiceId
                        ORDER BY created_at, event_id
                        """)
            .param("userId", userId)
            .param("invoiceId", invoiceId)
            .query(TimelineEvent.class)
            .list();
    }
}
