package io.github.baakiai.baaki.invoice;

import io.github.baakiai.baaki.client.ClientService;
import io.github.baakiai.baaki.common.error.ConflictException;
import io.github.baakiai.baaki.common.error.NotFoundException;
import io.github.baakiai.baaki.common.time.India;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class InvoiceService {

    private static final int DAYS_TO_WAIT_FOR_A_REPLY = 3;

    private final ClientService clients;
    private final InvoiceRepository invoices;
    private final TimelineRepository timeline;
    private final Clock clock;

    /** Saves the invoice and its first history line together. A repeated request returns the first one's invoice. */
    @Transactional
    Invoice add(UUID userId, UUID requestKey, NewInvoice newInvoice) {
        clients.checkExists(userId, newInvoice.clientId());

        Optional<Invoice> added = invoices.addIfNew(userId, requestKey, newInvoice);
        if (added.isEmpty()) {
            return findRepeated(userId, requestKey, newInvoice);
        }
        Invoice invoice = added.get();
        timeline.add(userId, invoice.invoiceId(), EventType.CREATED);
        log.info("Invoice added: userId={}, invoiceId={}", userId, invoice.invoiceId());
        return invoice;
    }

    List<InvoiceSummary> findAll(UUID userId, Optional<InvoiceStatus> status) {
        return invoices.findAll(userId, status);
    }

    /** Throws if the invoice doesn't exist or belongs to someone else. */
    public InvoiceDetails find(UUID userId, UUID invoiceId) {
        return new InvoiceDetails(findSummary(userId, invoiceId), timeline.findAll(userId, invoiceId));
    }

    /** Marks an invoice as paid, or undoes it. Setting the status it already has changes nothing. */
    @Transactional
    InvoiceDetails changeStatus(UUID userId, UUID invoiceId, StatusChange change) {
        InvoiceSummary current = findSummary(userId, invoiceId);
        if (current.version() == change.version() && current.status() == change.status()) {
            return find(userId, invoiceId);
        }

        boolean paid = change.status() == InvoiceStatus.PAID;
        LocalDate paidOn = paid ? India.today(clock) : null;
        if (!invoices.changeStatus(userId, invoiceId, change.version(), change.status(), paidOn)) {
            throw new ConflictException("This invoice has changed. Please reload it and try again");
        }
        timeline.add(userId, invoiceId, paid ? EventType.PAID : EventType.REOPENED);
        log.info("Invoice status changed: userId={}, invoiceId={}, status={}", userId, invoiceId, change.status());
        return find(userId, invoiceId);
    }

    /**
     * Moves the next check a few days on, but never to before the invoice is late. Doesn't ask for the version the
     * user was looking at: the message is already sent, so an old tab is no reason to refuse it.
     */
    @Transactional
    public void recordReminder(UUID userId, InvoiceSummary invoice) {
        LocalDate afterWaiting = India.today(clock).plusDays(DAYS_TO_WAIT_FOR_A_REPLY);
        LocalDate firstLateDay = invoice.dueDate().plusDays(1);
        LocalDate nextCheckOn = afterWaiting.isAfter(firstLateDay) ? afterWaiting : firstLateDay;

        if (!invoices.setNextCheck(userId, invoice.invoiceId(), nextCheckOn)) {
            throw new ConflictException("This invoice is already paid");
        }
        timeline.add(userId, invoice.invoiceId(), EventType.REMINDER_SENT);
        log.info("Reminder recorded: userId={}, invoiceId={}", userId, invoice.invoiceId());
    }

    /** Throws if the invoice doesn't exist or belongs to someone else. */
    public InvoiceSummary findSummary(UUID userId, UUID invoiceId) {
        return invoices.findById(userId, invoiceId)
            .orElseThrow(() -> new NotFoundException("Invoice not found"));
    }

    private Invoice findRepeated(UUID userId, UUID requestKey, NewInvoice newInvoice) {
        Invoice first = invoices.findByRequestKey(userId, requestKey);
        if (!newInvoice.matches(first)) {
            throw new ConflictException("This invoice was already saved with different details");
        }
        log.info("Repeated request ignored: userId={}, invoiceId={}", userId, first.invoiceId());
        return first;
    }
}
