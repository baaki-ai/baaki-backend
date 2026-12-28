package io.github.baakiai.baaki.invoice;

import io.github.baakiai.baaki.common.error.ConflictException;
import io.github.baakiai.baaki.common.error.InvalidFieldException;
import io.github.baakiai.baaki.common.error.NotFoundException;
import io.github.baakiai.baaki.common.time.India;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** An invoice is paid when its payments add up to its amount. Every change here keeps the two in step. */
@Service
@Slf4j
@RequiredArgsConstructor
class PaymentService {

    private static final int DAYS_TO_WAIT_FOR_THE_REST = 7;

    private final InvoiceService invoices;
    private final InvoiceRepository invoiceRows;
    private final PaymentRepository payments;
    private final TimelineRepository timeline;
    private final Clock clock;

    /** Saves money that arrived, and closes the invoice if nothing is owed any more. */
    @Transactional
    InvoiceDetails add(UUID userId, UUID invoiceId, UUID requestKey, NewPayment payment) {
        if (payment.paidOn().isAfter(India.today(clock))) {
            throw new InvalidFieldException("paidOn", "must not be in the future");
        }
        InvoiceSummary invoice = lock(userId, invoiceId);

        if (payments.addIfNew(userId, invoiceId, requestKey, payment)) {
            // Refusing also takes back the payment, because both are in one transaction
            checkOwed(invoice, payment);
            updateInvoice(userId, invoice, payment);
        } else if (payments.matches(userId, invoiceId, requestKey, payment)) {
            log.info("Repeated request ignored: userId={}, invoiceId={}", userId, invoiceId);
        } else {
            throw new ConflictException("This payment was already saved with different details");
        }
        return invoices.find(userId, invoiceId);
    }

    /** Takes back a payment that was added by mistake, and opens the invoice again if it was closed. */
    @Transactional
    InvoiceDetails remove(UUID userId, UUID invoiceId, UUID paymentId) {
        InvoiceSummary invoice = lock(userId, invoiceId);
        if (!payments.delete(userId, invoiceId, paymentId)) {
            throw new NotFoundException("Payment not found");
        }

        // A part-payment moved the next check, so the user has to look again. Closing the invoice didn't move it
        LocalDate nextCheckOn = invoice.status() == InvoiceStatus.PAID
            ? invoice.nextCheckOn()
            : invoice.notBeforeLate(India.today(clock));
        invoiceRows.setPayment(userId, invoiceId, InvoiceStatus.UNPAID, null, nextCheckOn);
        timeline.add(userId, invoiceId, EventType.REOPENED);
        log.info("Payment removed: userId={}, invoiceId={}, paymentId={}", userId, invoiceId, paymentId);
        return invoices.find(userId, invoiceId);
    }

    /** Marks an invoice as paid today, or undoes its last payment. The status it already has changes nothing. */
    @Transactional
    InvoiceDetails changeStatus(UUID userId, UUID invoiceId, StatusChange change) {
        InvoiceSummary current = lock(userId, invoiceId);
        if (current.version() != change.version()) {
            throw InvoiceService.changedSince();
        }
        if (current.status() == change.status()) {
            return invoices.find(userId, invoiceId);
        }
        if (change.status() == InvoiceStatus.PAID) {
            NewPayment theRest = new NewPayment(current.owedPaise(), India.today(clock));
            return add(userId, invoiceId, UUID.randomUUID(), theRest);
        }
        return remove(userId, invoiceId, payments.findAll(userId, invoiceId).getLast().paymentId());
    }

    /** Makes other changes to this invoice wait, so two payments at once can't both use what is still owed. */
    private InvoiceSummary lock(UUID userId, UUID invoiceId) {
        invoiceRows.lock(userId, invoiceId);
        return invoices.findSummary(userId, invoiceId);
    }

    private static void checkOwed(InvoiceSummary invoice, NewPayment payment) {
        if (invoice.status() == InvoiceStatus.PAID) {
            throw new ConflictException("This invoice is already paid");
        }
        if (payment.amountPaise() > invoice.owedPaise()) {
            throw new InvalidFieldException("amountPaise", "must not be more than what is still owed");
        }
    }

    private void updateInvoice(UUID userId, InvoiceSummary invoice, NewPayment payment) {
        UUID invoiceId = invoice.invoiceId();
        boolean paidInFull = payment.amountPaise() == invoice.owedPaise();
        if (paidInFull) {
            LocalDate lastPaidOn = payments.findAll(userId, invoiceId).getLast().paidOn();
            invoiceRows.setPayment(userId, invoiceId, InvoiceStatus.PAID, lastPaidOn, invoice.nextCheckOn());
        } else {
            LocalDate askForTheRestOn = invoice.notBeforeLate(payment.paidOn().plusDays(DAYS_TO_WAIT_FOR_THE_REST));
            // A promise may already have set a later day
            LocalDate nextCheckOn =
                askForTheRestOn.isAfter(invoice.nextCheckOn()) ? askForTheRestOn : invoice.nextCheckOn();
            invoiceRows.setPayment(userId, invoiceId, InvoiceStatus.UNPAID, null, nextCheckOn);
        }
        timeline.add(userId, invoiceId, paidInFull ? EventType.PAID : EventType.PART_PAID);
        log.info("Payment added: userId={}, invoiceId={}, paidInFull={}", userId, invoiceId, paidInFull);
    }
}
