package io.github.baakiai.baaki.common.time;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

/** Our users and their due dates are in India, whatever time zone the server uses. */
public final class India {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    public static LocalDate today(Clock clock) {
        return LocalDate.ofInstant(clock.instant(), ZONE);
    }

    private India() {
    }
}
