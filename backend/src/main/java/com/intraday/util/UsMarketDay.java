package com.intraday.util;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public final class UsMarketDay {

    private static final ZoneId NY = ZoneId.of("America/New_York");
    private static final LocalTime OPEN = LocalTime.of(9, 30);
    private static final LocalTime CLOSE = LocalTime.of(16, 0);

    private UsMarketDay() {}

    public static ZonedDateTime sessionOpenEt(LocalDate date) {
        return ZonedDateTime.of(date, OPEN, NY);
    }

    public static ZonedDateTime sessionCloseEt(LocalDate date) {
        return ZonedDateTime.of(date, CLOSE, NY);
    }

    public static long epochSecondsOpen(LocalDate date) {
        return sessionOpenEt(date).toEpochSecond();
    }

    public static long epochSecondsClose(LocalDate date) {
        return sessionCloseEt(date).toEpochSecond();
    }
}
