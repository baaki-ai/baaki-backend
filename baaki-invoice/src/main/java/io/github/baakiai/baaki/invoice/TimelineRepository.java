package io.github.baakiai.baaki.invoice;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class TimelineRepository {

    private static final String SELECT_EVENT = """
                        SELECT e.invoice_id, e.type, e.created_at, coalesce(m.body, r.body) AS text, r.promised_on
                        FROM timeline_event e
                        LEFT JOIN message m ON m.user_id = e.user_id AND m.message_id = e.event_id
                        LEFT JOIN reply r ON r.user_id = e.user_id AND r.reply_id = e.event_id
                        """;

    private final JdbcClient jdbc;

    void add(UUID userId, UUID invoiceId, EventType type) {
        add(userId, invoiceId, UUID.randomUUID(), type);
    }

    /** Takes the ID of the message or reply this line is about, so that its words can be shown. */
    void add(UUID userId, UUID invoiceId, UUID eventId, EventType type) {
        jdbc.sql("""
                        INSERT INTO timeline_event (user_id, event_id, invoice_id, type)
                        VALUES (:userId, :eventId, :invoiceId, :type)
                        """)
            .param("userId", userId)
            .param("eventId", eventId)
            .param("invoiceId", invoiceId)
            .param("type", type.name())
            .update();
    }

    /** Oldest first. */
    List<TimelineEvent> findAll(UUID userId, UUID invoiceId) {
        return jdbc.sql(SELECT_EVENT + """
                        WHERE e.user_id = :userId AND e.invoice_id = :invoiceId
                        ORDER BY e.created_at, e.event_id
                        """)
            .param("userId", userId)
            .param("invoiceId", invoiceId)
            .query(TimelineEvent.class)
            .list();
    }

    /** The history of every invoice, each oldest first. */
    Map<UUID, List<TimelineEvent>> findAll(UUID userId) {
        return jdbc.sql(SELECT_EVENT + """
                        WHERE e.user_id = :userId
                        ORDER BY e.created_at, e.event_id
                        """)
            .param("userId", userId)
            .query(new ByInvoice<>(TimelineEvent.class));
    }
}
