package io.github.baakiai.baaki.account;

import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class AccountRepository {

    private final JdbcClient jdbc;

    AccountRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<Account> findByFirebaseUid(String firebaseUid) {
        return jdbc.sql("""
                        SELECT user_id, email, name, sign_off, tone
                        FROM app_user
                        WHERE firebase_uid = :firebaseUid
                        """)
            .param("firebaseUid", firebaseUid)
            .query(Account.class)
            .optional();
    }

    /** Does nothing if the account already exists, so two requests at once can't create two. */
    void createIfMissing(String firebaseUid, String email, String name) {
        jdbc.sql("""
                        INSERT INTO app_user (user_id, firebase_uid, email, name)
                        VALUES (:userId, :firebaseUid, :email, left(:name, 100))
                        ON CONFLICT (firebase_uid) DO NOTHING
                        """)
            .param("userId", UUID.randomUUID())
            .param("firebaseUid", firebaseUid)
            .param("email", email)
            .param("name", name)
            .update();
    }

    Account saveSetup(UUID userId, SetupRequest setup) {
        return jdbc.sql("""
                        UPDATE app_user
                        SET name = :name, sign_off = :signOff, tone = :tone, updated_at = now()
                        WHERE user_id = :userId
                        RETURNING user_id, email, name, sign_off, tone
                        """)
            .param("name", setup.name())
            .param("signOff", setup.signOff())
            .param("tone", setup.tone())
            .param("userId", userId)
            .query(Account.class)
            .single();
    }
}
