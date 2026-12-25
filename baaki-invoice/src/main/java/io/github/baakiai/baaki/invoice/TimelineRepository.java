package io.github.baakiai.baaki.invoice;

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
}
