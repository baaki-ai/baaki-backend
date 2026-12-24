package io.github.baakiai.baaki.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/** Runs against a real Postgres in a temporary container. */
@SpringBootTest
@Testcontainers
class AccountTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17")
        .withCopyFileToContainer(
            MountableFile.forHostPath("../db/schema.sql"), "/docker-entrypoint-initdb.d/schema.sql");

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
