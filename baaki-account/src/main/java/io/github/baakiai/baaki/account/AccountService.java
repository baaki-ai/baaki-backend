package io.github.baakiai.baaki.account;

import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class AccountService {

    private final AccountRepository accounts;

    AccountService(AccountRepository accounts) {
        this.accounts = accounts;
    }

    /** Signs the person up on their first visit, and finds their account on every later one. */
    public Account findOrCreate(String firebaseUid, String email, String name) {
        return accounts.findByFirebaseUid(firebaseUid).orElseGet(() -> {
            accounts.createIfMissing(firebaseUid, email, name);
            return accounts.findByFirebaseUid(firebaseUid).orElseThrow();
        });
    }

    Account saveSetup(UUID userId, SetupRequest setup) {
        return accounts.saveSetup(userId, setup);
    }
}
