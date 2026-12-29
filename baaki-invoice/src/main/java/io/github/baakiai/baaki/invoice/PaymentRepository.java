package io.github.baakiai.baaki.invoice;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class PaymentRepository {

    private final JdbcClient jdbc;

    /** Returns false if this request was already saved, even when both arrive at the same moment. */
    boolean addIfNew(UUID userId, UUID invoiceId, UUID requestKey, NewPayment payment) {
        return jdbc.sql("""
                        INSERT INTO payment (user_id, payment_id, invoice_id, request_key, amount_paise, paid_on)
                        VALUES (:userId, :paymentId, :invoiceId, :requestKey, :amountPaise, :paidOn)
                        ON CONFLICT (user_id, request_key) DO NOTHING
                        """)
            .param("userId", userId)
            .param("paymentId", UUID.randomUUID())
            .param("invoiceId", invoiceId)
            .param("requestKey", requestKey)
            .param("amountPaise", payment.amountPaise())
            .param("paidOn", payment.paidOn())
            .update() == 1;
    }

    /** Whether the request saved with this key was for the same invoice and the same payment. */
    boolean matches(UUID userId, UUID invoiceId, UUID requestKey, NewPayment payment) {
        return jdbc.sql("""
                        SELECT invoice_id = :invoiceId AND amount_paise = :amountPaise AND paid_on = :paidOn
                        FROM payment
                        WHERE user_id = :userId AND request_key = :requestKey
                        """)
            .param("invoiceId", invoiceId)
            .param("amountPaise", payment.amountPaise())
            .param("paidOn", payment.paidOn())
            .param("userId", userId)
            .param("requestKey", requestKey)
            .query(Boolean.class)
            .single();
    }

    /** By the day the money arrived, oldest first. */
    List<Payment> findAll(UUID userId, UUID invoiceId) {
        return jdbc.sql("""
                        SELECT payment_id, amount_paise, paid_on
                        FROM payment
                        WHERE user_id = :userId AND invoice_id = :invoiceId
                        ORDER BY paid_on, created_at, payment_id
                        """)
            .param("userId", userId)
            .param("invoiceId", invoiceId)
            .query(Payment.class)
            .list();
    }

    /** The payments of every invoice, each in the same order as above. An invoice without payments isn't in the map. */
    Map<UUID, List<Payment>> findAll(UUID userId) {
        return jdbc.sql("""
                        SELECT invoice_id, payment_id, amount_paise, paid_on
                        FROM payment
                        WHERE user_id = :userId
                        ORDER BY paid_on, created_at, payment_id
                        """)
            .param("userId", userId)
            .query(new ByInvoice<>(Payment.class));
    }

    /** Returns false if there was nothing to delete. */
    boolean delete(UUID userId, UUID invoiceId, UUID paymentId) {
        return jdbc.sql("""
                        DELETE FROM payment
                        WHERE user_id = :userId AND invoice_id = :invoiceId AND payment_id = :paymentId
                        """)
            .param("userId", userId)
            .param("invoiceId", invoiceId)
            .param("paymentId", paymentId)
            .update() == 1;
    }
}
