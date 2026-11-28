package com.scs.util;

import java.time.LocalDate;
import java.time.ZoneId;

/** The school's local date (Indian Standard Time), independent of the server's time zone. */
public final class AppClock {

    public static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private AppClock() { }

    public static LocalDate today() { return LocalDate.now(ZONE); }
}
