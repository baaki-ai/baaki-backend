package io.github.baakiai.baaki.invoice;

import io.github.baakiai.baaki.client.ClientService;
import io.github.baakiai.baaki.common.error.ConflictException;
import io.github.baakiai.baaki.common.error.NotFoundException;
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
class InvoiceService {

    private final ClientService clients;
    private final InvoiceRepository invoices;
    private final TimelineRepository timeline;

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

    InvoiceDetails find(UUID userId, UUID invoiceId) {
        InvoiceSummary invoice = invoices.findById(userId, invoiceId)
            .orElseThrow(() -> new NotFoundException("Invoice not found"));
        return new InvoiceDetails(invoice, timeline.findAll(userId, invoiceId));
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
