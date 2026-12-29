package io.github.baakiai.baaki.account;

import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class AccountRepository {

    private final JdbcClient jdbc;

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

    /** Returns false if the account already exists, so two requests at once can't create two. */
    boolean createIfMissing(String firebaseUid, String email, String name) {
        return jdbc.sql("""
                        INSERT INTO app_user (user_id, firebase_uid, email, name)
                        VALUES (:userId, :firebaseUid, :email, left(:name, 100))
                        ON CONFLICT (firebase_uid) DO NOTHING
                        """)
            .param("userId", UUID.randomUUID())
            .param("firebaseUid", firebaseUid)
            .param("email", email)
            .param("name", name)
            .update() == 1;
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

    /** The database also deletes everything that belongs to the account. Returns its ID, or nothing if it's gone. */
    Optional<UUID> delete(String firebaseUid) {
        return jdbc.sql("DELETE FROM app_user WHERE firebase_uid = :firebaseUid RETURNING user_id")
            .param("firebaseUid", firebaseUid)
            .query(UUID.class)
            .optional();
    }
}
