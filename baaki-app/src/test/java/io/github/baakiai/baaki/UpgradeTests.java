package io.github.baakiai.baaki;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Other tests start with an empty database. This one upgrades a database that already has data. */
@SpringBootTest
@Import(TestDatabase.class)
class UpgradeTests {

    @Autowired
    DataSource database;

    @Autowired
    JdbcClient jdbc;

    @Test
    void invoicesAlreadySavedGetANextCheckDate() {
        upgradeTo("5");
        jdbc.sql("""
                 INSERT INTO upgrade.app_user (user_id, firebase_uid, email)
                 VALUES ('00000000-0000-0000-0000-000000000001', 'old-user', 'old@example.com');
                 INSERT INTO upgrade.client (user_id, client_id, name)
                 VALUES ('00000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000002', 'Bluepeak');
                 INSERT INTO upgrade.invoice (user_id, invoice_id, client_id, request_key, work, amount_paise, due_date)
                 VALUES ('00000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000003',
                         '00000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000004',
                         'Logo', 100, '2026-12-31')
                 """).update();

        upgradeTo("6");

        assertThat(jdbc.sql("SELECT next_check_on FROM upgrade.invoice").query(LocalDate.class).single())
            .isEqualTo("2027-01-01");
    }

    /** Uses its own schema, so the tables of the other tests aren't touched. */
    private void upgradeTo(String version) {
        Flyway.configure().dataSource(database).schemas("upgrade").target(version).load().migrate();
    }
}
