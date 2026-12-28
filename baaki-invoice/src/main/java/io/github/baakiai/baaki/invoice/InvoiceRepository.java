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
                               i.work, i.amount_paise, o.owed_paise, i.due_date, i.status, i.paid_on,
                               i.next_check_on, i.version
                        FROM invoice i
                        JOIN client c ON c.user_id = i.user_id AND c.client_id = i.client_id
                        JOIN invoice_owed o ON o.user_id = i.user_id AND o.invoice_id = i.invoice_id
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

    /** Unpaid invoices whose next check has come, or was missed. The most overdue come first. */
    List<DueInvoice> findDue(UUID userId, LocalDate today) {
        return jdbc.sql("""
                        SELECT i.invoice_id, c.name AS client_name, i.work, i.amount_paise, o.owed_paise, i.due_date,
                               e.type AS last_event
                        FROM invoice i
                        JOIN client c ON c.user_id = i.user_id AND c.client_id = i.client_id
                        JOIN invoice_owed o ON o.user_id = i.user_id AND o.invoice_id = i.invoice_id
                        JOIN (SELECT DISTINCT ON (invoice_id) invoice_id, type
                              FROM timeline_event
                              -- A correction doesn't change what the user has to do next
                              WHERE user_id = :userId AND type <> 'CORRECTED'
                              ORDER BY invoice_id, created_at DESC, event_id DESC) e ON e.invoice_id = i.invoice_id
                        WHERE i.user_id = :userId AND i.status = 'UNPAID' AND i.next_check_on <= :today
                        ORDER BY i.due_date, i.created_at, i.invoice_id
                        """)
            .param("userId", userId)
            .param("today", today)
            .query(DueInvoice.class)
            .list();
    }

    long sumLate(UUID userId, LocalDate today) {
        return jdbc.sql("""
                        SELECT coalesce(sum(o.owed_paise), 0)
                        FROM invoice i
                        JOIN invoice_owed o ON o.user_id = i.user_id AND o.invoice_id = i.invoice_id
                        WHERE i.user_id = :userId AND i.status = 'UNPAID' AND i.due_date < :today
                        """)
            .param("userId", userId)
            .param("today", today)
            .query(Long.class)
            .single();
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

    /** Makes other changes to this invoice wait until this transaction ends. */
    void lock(UUID userId, UUID invoiceId) {
        jdbc.sql("SELECT 1 FROM invoice WHERE user_id = :userId AND invoice_id = :invoiceId FOR UPDATE")
            .param("userId", userId)
            .param("invoiceId", invoiceId)
            .query(Integer.class)
            .optional();
    }

    /** Only call this while holding the lock, right after changing the payments. */
    void setPayment(UUID userId, UUID invoiceId, InvoiceStatus status, LocalDate paidOn, LocalDate nextCheckOn) {
        jdbc.sql("""
                        UPDATE invoice
                        SET status = :status, paid_on = :paidOn, next_check_on = :nextCheckOn,
                            version = version + 1, updated_at = now()
                        WHERE user_id = :userId AND invoice_id = :invoiceId
                        """)
            .param("status", status.name())
            .param("paidOn", paidOn)
            .param("nextCheckOn", nextCheckOn)
            .param("userId", userId)
            .param("invoiceId", invoiceId)
            .update();
    }

    /** Changes nothing and returns false if the invoice is no longer at this version. */
    boolean correct(UUID userId, UUID invoiceId, Correction correction, LocalDate nextCheckOn) {
        return jdbc.sql("""
                        UPDATE invoice
                        SET work = :work, amount_paise = :amountPaise, due_date = :dueDate,
                            next_check_on = :nextCheckOn, version = version + 1, updated_at = now()
                        WHERE user_id = :userId AND invoice_id = :invoiceId AND version = :version
                        """)
            .param("work", correction.work())
            .param("amountPaise", correction.amountPaise())
            .param("dueDate", correction.dueDate())
            .param("nextCheckOn", nextCheckOn)
            .param("userId", userId)
            .param("invoiceId", invoiceId)
            .param("version", correction.version())
            .update() == 1;
    }

    /** Also deletes its history, messages and replies. Returns false if there was nothing to delete. */
    boolean delete(UUID userId, UUID invoiceId) {
        return jdbc.sql("DELETE FROM invoice WHERE user_id = :userId AND invoice_id = :invoiceId")
            .param("userId", userId)
            .param("invoiceId", invoiceId)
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
