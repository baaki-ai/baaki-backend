package io.github.baakiai.baaki.invoice;

import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class InvoiceRepository {

    private final JdbcClient jdbc;

    /** Returns nothing if this request was already saved, even when both arrive at the same moment. */
    Optional<Invoice> addIfNew(UUID userId, UUID requestKey, NewInvoice invoice) {
        return jdbc.sql("""
                        INSERT INTO invoice (user_id, invoice_id, client_id, request_key, work, amount_paise, due_date)
                        VALUES (:userId, :invoiceId, :clientId, :requestKey, :work, :amountPaise, :dueDate)
                        ON CONFLICT (user_id, request_key) DO NOTHING
                        RETURNING invoice_id, client_id, work, amount_paise, due_date, status, version
                        """)
            .param("userId", userId)
            .param("invoiceId", UUID.randomUUID())
            .param("clientId", invoice.clientId())
            .param("requestKey", requestKey)
            .param("work", invoice.work())
            .param("amountPaise", invoice.amountPaise())
            .param("dueDate", invoice.dueDate())
            .query(Invoice.class)
            .optional();
    }

    Invoice findByRequestKey(UUID userId, UUID requestKey) {
        return jdbc.sql("""
                        SELECT invoice_id, client_id, work, amount_paise, due_date, status, version
                        FROM invoice
                        WHERE user_id = :userId AND request_key = :requestKey
                        """)
            .param("userId", userId)
            .param("requestKey", requestKey)
            .query(Invoice.class)
            .single();
    }
}
