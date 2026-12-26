package io.github.baakiai.baaki.message;

import io.github.baakiai.baaki.account.Account;
import io.github.baakiai.baaki.client.Client;
import io.github.baakiai.baaki.client.ClientService;
import io.github.baakiai.baaki.common.error.ConflictException;
import io.github.baakiai.baaki.common.time.India;
import io.github.baakiai.baaki.invoice.InvoiceService;
import io.github.baakiai.baaki.invoice.InvoiceStatus;
import io.github.baakiai.baaki.invoice.InvoiceSummary;
import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class DraftService {

    private final InvoiceService invoices;
    private final ClientService clients;
    private final Clock clock;

    /** Writes the message fresh each time, so it always has today's number of late days. Nothing is saved or sent. */
    Drafts write(Account account, UUID invoiceId) {
        InvoiceSummary invoice = invoices.findSummary(account.userId(), invoiceId);
        if (invoice.status() == InvoiceStatus.PAID) {
            throw new ConflictException("This invoice is already paid");
        }
        if (!account.setupComplete()) {
            throw new ConflictException("Finish setting up your account first");
        }

        Client client = clients.find(account.userId(), invoice.clientId());
        String tone = client.tone() == null ? account.tone() : client.tone();
        return new Drafts(
            tone, MessageTemplates.write(invoice, client.contactPerson(), account.signOff(), India.today(clock)));
    }
}
