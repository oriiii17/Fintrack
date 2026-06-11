package com.fintrack.util;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

public final class AppClock {
    private static Clock clock = Clock.system(ZoneId.systemDefault());

    private AppClock() {
    }

    public static LocalDate today() {
        return LocalDate.now(clock);
    }

    public static Clock clock() {
        return clock;
    }

    public static void useClock(Clock newClock) {
        clock = newClock == null ? Clock.system(ZoneId.systemDefault()) : newClock;
    }
}
