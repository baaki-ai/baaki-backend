package io.github.baakiai.baaki.invoice;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class InvoiceRepository {

    private static final String SELECT_SUMMARY = """
                        SELECT i.invoice_id, i.client_id, c.name AS client_name,
                               i.work, i.amount_paise, i.due_date, i.status, i.paid_on,
                               i.next_check_on, i.version
                        FROM invoice i
                        JOIN client c ON c.user_id = i.user_id AND c.client_id = i.client_id
                        """;

    private final JdbcClient jdbc;

    /** Returns nothing if this request was already saved, even when both arrive at the same moment. */
    Optional<Invoice> addIfNew(UUID userId, UUID requestKey, NewInvoice invoice) {
        return jdbc.sql("""
                        INSERT INTO invoice (user_id, invoice_id, client_id, request_key, work, amount_paise,
                                             due_date, next_check_on)
                        VALUES (:userId, :invoiceId, :clientId, :requestKey, :work, :amountPaise,
                                :dueDate, :nextCheckOn)
                        ON CONFLICT (user_id, request_key) DO NOTHING
                        RETURNING invoice_id, client_id, work, amount_paise, due_date, status, next_check_on, version
                        """)
            .param("userId", userId)
            .param("invoiceId", UUID.randomUUID())
            .param("clientId", invoice.clientId())
            .param("requestKey", requestKey)
            .param("work", invoice.work())
            .param("amountPaise", invoice.amountPaise())
            .param("dueDate", invoice.dueDate())
            .param("nextCheckOn", invoice.firstCheckOn())
            .query(Invoice.class)
            .optional();
    }

    /** Newest first. Without a status, returns both paid and unpaid. */
    List<InvoiceSummary> findAll(UUID userId, Optional<InvoiceStatus> status) {
        return jdbc.sql(SELECT_SUMMARY + """
                        WHERE i.user_id = :userId
                          AND (CAST(:status AS varchar) IS NULL OR i.status = :status)
                        ORDER BY i.created_at DESC, i.invoice_id
                        """)
            .param("userId", userId)
            .param("status", status.map(InvoiceStatus::name).orElse(null))
            .query(InvoiceSummary.class)
            .list();
    }

    /** Finds nothing if the invoice belongs to someone else. */
    Optional<InvoiceSummary> findById(UUID userId, UUID invoiceId) {
        return jdbc.sql(SELECT_SUMMARY + """
                        WHERE i.user_id = :userId AND i.invoice_id = :invoiceId
                        """)
            .param("userId", userId)
            .param("invoiceId", invoiceId)
            .query(InvoiceSummary.class)
            .optional();
    }

    /** Changes nothing and returns false if the invoice is no longer at this version. */
    boolean changeStatus(UUID userId, UUID invoiceId, int version, InvoiceStatus status, LocalDate paidOn) {
        return jdbc.sql("""
                        UPDATE invoice
                        SET status = :status, paid_on = :paidOn, version = version + 1, updated_at = now()
                        WHERE user_id = :userId AND invoice_id = :invoiceId AND version = :version
                        """)
            .param("status", status.name())
            .param("paidOn", paidOn)
            .param("userId", userId)
            .param("invoiceId", invoiceId)
            .param("version", version)
            .update() == 1;
    }

    /** Changes nothing and returns false if the invoice is paid. */
    boolean setNextCheck(UUID userId, UUID invoiceId, LocalDate nextCheckOn) {
        return jdbc.sql("""
                        UPDATE invoice
                        SET next_check_on = :nextCheckOn, version = version + 1, updated_at = now()
                        WHERE user_id = :userId AND invoice_id = :invoiceId AND status = 'UNPAID'
                        """)
            .param("nextCheckOn", nextCheckOn)
            .param("userId", userId)
            .param("invoiceId", invoiceId)
            .update() == 1;
    }

    Invoice findByRequestKey(UUID userId, UUID requestKey) {
        return jdbc.sql("""
                        SELECT invoice_id, client_id, work, amount_paise, due_date, status, next_check_on, version
                        FROM invoice
                        WHERE user_id = :userId AND request_key = :requestKey
                        """)
            .param("userId", userId)
            .param("requestKey", requestKey)
            .query(Invoice.class)
            .single();
    }
}
