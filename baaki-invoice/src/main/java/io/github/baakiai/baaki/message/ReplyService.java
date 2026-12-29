package io.github.baakiai.baaki.message;

import io.github.baakiai.baaki.common.error.ConflictException;
import io.github.baakiai.baaki.common.error.InvalidFieldException;
import io.github.baakiai.baaki.common.time.India;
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
class ReplyService {

    private static final int DAYS_TO_FIX_A_PROBLEM = 7;

    private final InvoiceService invoices;
    private final ReplyRepository replies;
    private final Clock clock;

    /**
     * Saves the reply, and updates its invoice in the same transaction. A repeated request changes nothing.
     * No reply ever closes an invoice: only the user can say that the money has arrived.
     */
    @Transactional
    InvoiceDetails add(UUID userId, UUID invoiceId, UUID requestKey, NewReply reply) {
        LocalDate today = India.today(clock);
        checkPromisedDate(reply, today);
        InvoiceSummary invoice = invoices.findSummary(userId, invoiceId);
        UUID replyId = UUID.randomUUID();
        if (replies.addIfNew(userId, invoiceId, replyId, requestKey, reply)) {
            invoices.recordFollowUp(
                userId, invoiceId, replyId, reply.type().getEvent(), nextCheck(reply, invoice, today));
        } else if (replies.matches(userId, invoiceId, requestKey, reply)) {
            log.info("Repeated request ignored: userId={}, invoiceId={}", userId, invoiceId);
        } else {
            throw new ConflictException("This reply was already saved with different details");
        }
        return invoices.find(userId, invoiceId);
    }

    private static LocalDate nextCheck(NewReply reply, InvoiceSummary invoice, LocalDate today) {
        return switch (reply.type()) {
            case PROMISE -> invoice.notBeforeLate(reply.promisedOn().plusDays(1));
            case PROBLEM -> today.plusDays(DAYS_TO_FIX_A_PROBLEM);
            // The user has something to do now: check their bank, or answer
            case SAYS_PAID, OTHER -> today;
        };
    }

    private static void checkPromisedDate(NewReply reply, LocalDate today) {
        LocalDate promisedOn = reply.promisedOn();
        if (reply.type() != ReplyType.PROMISE) {
            if (promisedOn != null) {
                throw new InvalidFieldException("promisedOn", "must be empty unless the reply is a promise");
            }
        } else if (promisedOn == null) {
            throw new InvalidFieldException("promisedOn", "must not be empty for a promise");
        } else if (promisedOn.isBefore(today) || promisedOn.isAfter(today.plusYears(1))) {
            // A mistyped year would hide the invoice until then
            throw new InvalidFieldException("promisedOn", "must be from today to a year from now");
        }
    }
}
