package com.advocate.office.common;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Single authoritative business timezone for Indian District Court dates (Asia/Kolkata).
 * Avoids midnight drift when cloud containers run in UTC (audit section 17, DEF-004).
 */
public final class BusinessClock {

    public static final ZoneId COURT_ZONE = ZoneId.of("Asia/Kolkata");

    private BusinessClock() {}

    public static LocalDate today() {
        return LocalDate.now(COURT_ZONE);
    }
}
