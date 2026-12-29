package io.github.baakiai.baaki.export;

import io.github.baakiai.baaki.account.Account;
import io.github.baakiai.baaki.client.ClientService;
import io.github.baakiai.baaki.invoice.InvoiceService;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
class ExportService {

    private final ClientService clients;
    private final InvoiceService invoices;
    private final Clock clock;

    /** All queries see the same moment, so a payment saved meanwhile can't be in one list and missing in another. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public AccountData export(Account account) {
        AccountData data = new AccountData(
            clock.instant(), account, clients.findAll(account.userId()), invoices.findAllDetails(account.userId()));
        log.info("Data exported: userId={}, invoices={}", account.userId(), data.invoices().size());
        return data;
    }
}
