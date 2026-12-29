package io.github.baakiai.baaki.message;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class ReplyRepository {

    private final JdbcClient jdbc;

    /** Returns false if this request was already saved, even when both arrive at the same moment. */
    boolean addIfNew(UUID userId, UUID invoiceId, UUID replyId, UUID requestKey, NewReply reply) {
        return jdbc.sql("""
                        INSERT INTO reply (user_id, reply_id, invoice_id, request_key, type, body, promised_on)
                        VALUES (:userId, :replyId, :invoiceId, :requestKey, :type, :body, :promisedOn)
                        ON CONFLICT (user_id, request_key) DO NOTHING
                        """)
            .param("userId", userId)
            .param("replyId", replyId)
            .param("invoiceId", invoiceId)
            .param("requestKey", requestKey)
            .param("type", reply.type().name())
            .param("body", reply.body())
            .param("promisedOn", reply.promisedOn())
            .update() == 1;
    }

    /** Whether the request saved with this key was for the same invoice and the same reply. */
    boolean matches(UUID userId, UUID invoiceId, UUID requestKey, NewReply reply) {
        return jdbc.sql("""
                        SELECT invoice_id = :invoiceId AND type = :type AND body = :body
                               AND promised_on IS NOT DISTINCT FROM CAST(:promisedOn AS date)
                        FROM reply
                        WHERE user_id = :userId AND request_key = :requestKey
                        """)
            .param("invoiceId", invoiceId)
            .param("type", reply.type().name())
            .param("body", reply.body())
            .param("promisedOn", reply.promisedOn())
            .param("userId", userId)
            .param("requestKey", requestKey)
            .query(Boolean.class)
            .single();
    }
}
