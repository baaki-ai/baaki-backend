package io.github.baakiai.baaki.account;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accounts;

    /** The account of the person this token belongs to. */
    public Account findOrCreate(Jwt token) {
        return findOrCreate(token.getSubject(), token.getClaimAsString("email"), token.getClaimAsString("name"));
    }

    /** Signs the person up on their first visit, and finds their account on every later one. */
    Account findOrCreate(String firebaseUid, String email, String name) {
        return accounts.findByFirebaseUid(firebaseUid).orElseGet(() -> {
            boolean created = accounts.createIfMissing(firebaseUid, email, name);
            Account account = accounts.findByFirebaseUid(firebaseUid).orElseThrow();
            if (created) {
                log.info("Account created: userId={}", account.userId());
            }
            return account;
        });
    }

    Account saveSetup(UUID userId, SetupRequest setup) {
        Account account = accounts.saveSetup(userId, setup);
        log.info("Setup saved: userId={}", userId);
        return account;
    }

    /** Deletes the account and everything saved in it, for good. A repeated request finds nothing, and that's fine. */
    void delete(Jwt token) {
        accounts.delete(token.getSubject())
            .ifPresent(userId -> log.info("Account deleted: userId={}", userId));
    }
}
