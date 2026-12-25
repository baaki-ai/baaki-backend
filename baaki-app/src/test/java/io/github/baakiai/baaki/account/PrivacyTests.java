package io.github.baakiai.baaki.account;

import static io.github.baakiai.baaki.account.TestUsers.signedInAs;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.baakiai.baaki.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** Kabir must never see or change Meera's account. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class PrivacyTests {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    AccountService accounts;

    Account meera;
    Account kabir;

    @BeforeEach
    void createBothAccounts() {
        meera = accounts.findOrCreate("meera-id", "meera@example.com", "Meera");
        kabir = accounts.findOrCreate("kabir-id", "kabir@example.com", "Kabir");
    }

    @Test
    void eachPersonSeesOnlyTheirOwnAccount() {
        assertThat(mvc.get().uri("/api/v1/me").with(signedInAs("meera")))
            .bodyJson().extractingPath("$.email").isEqualTo("meera@example.com");
        assertThat(mvc.get().uri("/api/v1/me").with(signedInAs("kabir")))
            .bodyJson().extractingPath("$.email").isEqualTo("kabir@example.com");
    }

    @Test
    void askingForSomeoneElsesAccountReturnsYourOwn() {
        assertThat(mvc.get().uri("/api/v1/me?userId={id}", meera.userId()).with(signedInAs("kabir")))
            .bodyJson().extractingPath("$.email").isEqualTo("kabir@example.com");
    }

    @Test
    void savingWithSomeoneElsesIdChangesOnlyYourOwn() {
        String json = """
            {"userId": "%s", "name": "Changed", "signOff": "Changed", "tone": "firm"}
            """.formatted(meera.userId());

        assertThat(mvc.put().uri("/api/v1/me?userId={id}", meera.userId()).with(signedInAs("kabir"))
            .contentType(MediaType.APPLICATION_JSON).content(json))
            .bodyJson().extractingPath("$.userId").isEqualTo(kabir.userId().toString());

        assertThat(accounts.findOrCreate("meera-id", "meera@example.com", "Meera")).isEqualTo(meera);
    }
}
