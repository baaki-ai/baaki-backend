package io.github.baakiai.baaki.message;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RupeesTests {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        5            | ₹0.05
        99900        | ₹999
        100000       | ₹1,000
        4500000      | ₹45,000
        10001950     | ₹1,00,019.50
        1234567800   | ₹1,23,45,678
        100000000000 | ₹1,00,00,00,000
        """)
    void groupsDigitsTheIndianWay(long paise, String expected) {
        assertThat(Rupees.format(paise)).isEqualTo(expected);
    }
}
