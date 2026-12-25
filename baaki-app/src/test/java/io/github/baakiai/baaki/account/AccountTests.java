package io.github.baakiai.baaki.account;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.baakiai.baaki.TestDatabase;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(TestDatabase.class)
class AccountTests {

    @Autowired
    AccountService accounts;

    @Autowired
    JdbcClient jdbc;

    @Test
    void createsAnAccountOnTheFirstVisit() {
        Account asha = accounts.findOrCreate("asha-id", "asha@example.com", "Asha Rao");

        assertThat(asha.email()).isEqualTo("asha@example.com");
        assertThat(asha.name()).isEqualTo("Asha Rao");
    }

    @Test
    void shortensAVeryLongGoogleName() {
        Account account = accounts.findOrCreate("long-id", "long@example.com", "a".repeat(101));

        assertThat(account.name()).isEqualTo("a".repeat(100));
    }

    @Test
    void findsTheSameAccountOnTheNextVisit() {
        Account first = accounts.findOrCreate("ravi-id", "ravi@example.com", "Ravi");
        Account second = accounts.findOrCreate("ravi-id", "ravi@example.com", "Ravi");

        assertThat(second).isEqualTo(first);
    }

    @Test
    void createsOneAccountWhenManyRequestsArriveTogether() throws Exception {
        Callable<UUID> visit = () -> accounts.findOrCreate("meera-id", "meera@example.com", "Meera").userId();

        try (var threads = Executors.newFixedThreadPool(10)) {
            var results = threads.invokeAll(Collections.nCopies(10, visit));

            UUID expected = results.getFirst().get();
            for (var result : results) {
                assertThat(result.get()).isEqualTo(expected);
            }
        }
        assertThat(jdbc.sql("SELECT count(*) FROM app_user WHERE firebase_uid = 'meera-id'")
            .query(Integer.class).single()).isEqualTo(1);
    }
}
