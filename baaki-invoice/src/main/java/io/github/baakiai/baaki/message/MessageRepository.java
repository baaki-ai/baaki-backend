package io.github.baakiai.baaki.message;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class MessageRepository {

    private final JdbcClient jdbc;

    /** Returns false if this request was already saved, even when both arrive at the same moment. */
    boolean addIfNew(UUID userId, UUID invoiceId, UUID messageId, UUID requestKey, SentMessage message) {
        return jdbc.sql("""
                        INSERT INTO message (user_id, message_id, invoice_id, request_key, tone, body)
                        VALUES (:userId, :messageId, :invoiceId, :requestKey, :tone, :body)
                        ON CONFLICT (user_id, request_key) DO NOTHING
                        """)
            .param("userId", userId)
            .param("messageId", messageId)
            .param("invoiceId", invoiceId)
            .param("requestKey", requestKey)
            .param("tone", message.tone())
            .param("body", message.body())
            .update() == 1;
    }

    /** Whether the request saved with this key was for the same invoice and the same message. */
    boolean matches(UUID userId, UUID invoiceId, UUID requestKey, SentMessage message) {
        return jdbc.sql("""
                        SELECT invoice_id = :invoiceId AND tone = :tone AND body = :body
                        FROM message
                        WHERE user_id = :userId AND request_key = :requestKey
                        """)
            .param("invoiceId", invoiceId)
            .param("tone", message.tone())
            .param("body", message.body())
            .param("userId", userId)
            .param("requestKey", requestKey)
            .query(Boolean.class)
            .single();
    }
}
