package io.github.baakiai.baaki.message;

import io.github.baakiai.baaki.common.error.ConflictException;
import io.github.baakiai.baaki.common.time.India;
import io.github.baakiai.baaki.invoice.EventType;
import io.github.baakiai.baaki.invoice.InvoiceDetails;
import io.github.baakiai.baaki.invoice.InvoiceService;
import io.github.baakiai.baaki.invoice.InvoiceSummary;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
class MessageService {

    private static final int DAYS_TO_WAIT_FOR_A_REPLY = 3;

    private final InvoiceService invoices;
    private final MessageRepository messages;
    private final Clock clock;

    /** Saves the message, and updates its invoice in the same transaction. A repeated request changes nothing. */
    @Transactional
    InvoiceDetails recordSent(UUID userId, UUID invoiceId, UUID requestKey, SentMessage message) {
        InvoiceSummary invoice = invoices.findSummary(userId, invoiceId);
        UUID messageId = UUID.randomUUID();
        if (messages.addIfNew(userId, invoiceId, messageId, requestKey, message)) {
            LocalDate nextCheckOn = invoice.notBeforeLate(India.today(clock).plusDays(DAYS_TO_WAIT_FOR_A_REPLY));
            invoices.recordFollowUp(userId, invoiceId, messageId, EventType.REMINDER_SENT, nextCheckOn);
        } else if (messages.matches(userId, invoiceId, requestKey, message)) {
            log.info("Repeated request ignored: userId={}, invoiceId={}", userId, invoiceId);
        } else {
            throw new ConflictException("This message was already saved with different details");
        }
        return invoices.find(userId, invoiceId);
    }
}
