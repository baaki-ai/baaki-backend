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

    Today findToday(UUID userId) {
        LocalDate today = India.today(clock);
        return new Today(invoices.sumLate(userId, today), invoices.findDue(userId, today));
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
            throw changedSince();
        }
        timeline.add(userId, invoiceId, paid ? EventType.PAID : EventType.REOPENED);
        log.info("Invoice status changed: userId={}, invoiceId={}, status={}", userId, invoiceId, change.status());
        return find(userId, invoiceId);
    }

    /** Fixes the details of an unpaid invoice. A repeated request, or one that changes nothing, isn't in the history. */
    @Transactional
    InvoiceDetails correct(UUID userId, UUID invoiceId, Correction correction) {
        InvoiceSummary current = findSummary(userId, invoiceId);
        if (correction.matches(current)) {
            return find(userId, invoiceId);
        }
        if (current.status() == InvoiceStatus.PAID) {
            throw new ConflictException("This invoice is already paid. Undo the payment to correct it");
        }

        if (!invoices.correct(userId, invoiceId, correction, current.nextCheckIfDue(correction.dueDate()))) {
            throw changedSince();
        }
        timeline.add(userId, invoiceId, EventType.CORRECTED);
        log.info("Invoice corrected: userId={}, invoiceId={}", userId, invoiceId);
        return find(userId, invoiceId);
    }

    /** Deletes the invoice and everything saved about it, for good. */
    void delete(UUID userId, UUID invoiceId) {
        if (!invoices.delete(userId, invoiceId)) {
            throw notFound();
        }
        log.info("Invoice deleted: userId={}, invoiceId={}", userId, invoiceId);
    }

    /**
     * Adds what happened to the history, and sets the day to look at the invoice again. Doesn't ask for the version
     * the user was looking at: this has already happened, so an old tab is no reason to refuse it.
     */
    @Transactional
    public void recordFollowUp(UUID userId, UUID invoiceId, EventType event, LocalDate nextCheckOn) {
        if (!invoices.setNextCheck(userId, invoiceId, nextCheckOn)) {
            throw new ConflictException("This invoice is already paid");
        }
        timeline.add(userId, invoiceId, event);
        log.info("Follow-up recorded: userId={}, invoiceId={}, event={}", userId, invoiceId, event);
    }

    /** Throws if the invoice doesn't exist or belongs to someone else. */
    public InvoiceSummary findSummary(UUID userId, UUID invoiceId) {
        return invoices.findById(userId, invoiceId)
            .orElseThrow(InvoiceService::notFound);
    }

    private Invoice findRepeated(UUID userId, UUID requestKey, NewInvoice newInvoice) {
        Invoice first = invoices.findByRequestKey(userId, requestKey);
        if (!newInvoice.matches(first)) {
            throw new ConflictException("This invoice was already saved with different details");
        }
        log.info("Repeated request ignored: userId={}, invoiceId={}", userId, first.invoiceId());
        return first;
    }

    private static NotFoundException notFound() {
        return new NotFoundException("Invoice not found");
    }

    private static ConflictException changedSince() {
        return new ConflictException("This invoice has changed. Please reload it and try again");
    }
}
